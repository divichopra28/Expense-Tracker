package service;

import model.Expense;
import storage.ExpenseStorage;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Business logic layer for the Expense Tracker.
 *
 * All filtering, sorting, aggregation, and budget-checking logic is
 * UNCHANGED from Tier 2. The only differences are:
 *   1. Constructor now accepts a userId for multi-user support.
 *   2. CRUD operations delegate directly to ExpenseStorage (SQLite) instead
 *      of maintaining a separate in-memory list that is batch-written to CSV.
 *   3. autoSave() is a no-op — SQLite persists on every operation.
 */
public class ExpenseService {

    /** In-memory snapshot loaded from the DB on startup. */
    private final List<Expense> expenses;

    /** Tracks the highest id ever seen to avoid ID conflicts (informational). */
    private int maxId;

    /** Budget limits per category: category → limit amount (also persisted in DB). */
    private final Map<String, Double> budgetLimits;

    /** Storage implementation (SQLite-backed). */
    private final ExpenseStorage storage;

    /** The logged-in user's id — all queries are scoped to this user. */
    private final int userId;

    // ─── Constructors ─────────────────────────────────────────────────────────────

    /**
     * Primary GUI constructor.
     *
     * @param storage  SQLite storage implementation
     * @param userId   Id of the currently logged-in user
     */
    public ExpenseService(ExpenseStorage storage, int userId) {
        this.storage      = storage;
        this.userId       = userId;
        this.expenses     = new ArrayList<>(storage.getAllExpenses(userId));
        this.budgetLimits = new HashMap<>(storage.getAllBudgets(userId));
        this.maxId        = expenses.stream()
                                    .mapToInt(Expense::getId)
                                    .max()
                                    .orElse(0);
        System.out.println("[Service] Loaded " + expenses.size() +
                           " expense(s) and " + budgetLimits.size() +
                           " budget(s) for userId=" + userId);
    }

    /**
     * Legacy constructor — kept so the old console Main.java still compiles.
     * Defaults to userId = 1.
     */
    public ExpenseService(ExpenseStorage storage) {
        this(storage, 1);
    }

    // ─── CRUD Operations ─────────────────────────────────────────────────────────

    /**
     * Adds a new expense. The id is assigned by SQLite (auto-increment) and
     * written back into the Expense object.
     *
     * @param e Expense to add (id field is overwritten by the DB)
     */
    public void addExpense(Expense e) {
        storage.insertExpense(e, userId);   // sets e.id from generated key
        expenses.add(e);
        maxId = Math.max(maxId, e.getId());
    }

    /**
     * Deletes an expense by its id.
     *
     * @param id Id of the expense to remove
     * @return true if found and deleted, false otherwise
     */
    public boolean deleteExpense(int id) {
        boolean removed = expenses.removeIf(e -> e.getId() == id);
        if (removed) {
            storage.deleteExpense(id);
        }
        return removed;
    }

    /**
     * Edits an existing expense by id.
     * Null / invalid arguments preserve the existing field value (same rule as Tier 2).
     *
     * @param id          Id of the expense to edit
     * @param newTitle    New title (null to keep existing)
     * @param newAmount   New amount (-1 to keep existing)
     * @param newCategory New category (null to keep existing)
     * @param newDate     New date (null to keep existing)
     * @return true if the expense was found and updated
     */
    public boolean editExpense(int id, String newTitle, double newAmount,
                               String newCategory, LocalDate newDate) {
        Optional<Expense> match = expenses.stream()
                                          .filter(e -> e.getId() == id)
                                          .findFirst();
        if (match.isPresent()) {
            Expense e = match.get();
            if (newTitle    != null && !newTitle.isBlank())    e.setTitle(newTitle);
            if (newAmount   > 0)                               e.setAmount(newAmount);
            if (newCategory != null && !newCategory.isBlank()) e.setCategory(newCategory);
            if (newDate     != null)                           e.setDate(newDate);
            storage.updateExpense(e);
            return true;
        }
        return false;
    }

    // ─── Retrieval & Filtering ────────────────────────────────────────────────────

    /** Returns a copy of the full in-memory expense list. */
    public List<Expense> getAllExpenses() {
        return new ArrayList<>(expenses);
    }

    /**
     * Reloads all expenses from the DB — use this when you need a guaranteed
     * fresh snapshot (e.g., after a SwingWorker background operation).
     */
    public void reload() {
        expenses.clear();
        expenses.addAll(storage.getAllExpenses(userId));
        budgetLimits.clear();
        budgetLimits.putAll(storage.getAllBudgets(userId));
        maxId = expenses.stream().mapToInt(Expense::getId).max().orElse(0);
    }

    /** Filters expenses by category (case-insensitive). */
    public List<Expense> filterByCategory(String category) {
        return expenses.stream()
                       .filter(e -> e.getCategory().equalsIgnoreCase(category))
                       .collect(Collectors.toList());
    }

    /** Filters expenses by month and year. */
    public List<Expense> filterByMonth(int month, int year) {
        return expenses.stream()
                       .filter(e -> e.getDate().getMonthValue() == month
                                 && e.getDate().getYear()       == year)
                       .collect(Collectors.toList());
    }

    /** Searches expenses whose title contains the keyword (case-insensitive). */
    public List<Expense> searchByKeyword(String keyword) {
        String lower = keyword.toLowerCase();
        return expenses.stream()
                       .filter(e -> e.getTitle().toLowerCase().contains(lower))
                       .collect(Collectors.toList());
    }

    /**
     * Multi-field search used by the Search panel.
     *
     * @param keyword     Title keyword (empty = skip)
     * @param category    Exact category match (empty = skip)
     * @param from        Start date inclusive (null = skip)
     * @param to          End date inclusive (null = skip)
     * @param minAmount   Minimum amount (0 = skip)
     * @param maxAmount   Maximum amount (0 = skip)
     */
    public List<Expense> advancedSearch(String keyword, String category,
                                        LocalDate from, LocalDate to,
                                        double minAmount, double maxAmount) {
        return expenses.stream()
            .filter(e -> keyword.isBlank()
                || e.getTitle().toLowerCase().contains(keyword.toLowerCase()))
            .filter(e -> category.isBlank()
                || e.getCategory().equalsIgnoreCase(category))
            .filter(e -> from == null || !e.getDate().isBefore(from))
            .filter(e -> to   == null || !e.getDate().isAfter(to))
            .filter(e -> minAmount <= 0 || e.getAmount() >= minAmount)
            .filter(e -> maxAmount <= 0 || e.getAmount() <= maxAmount)
            .collect(Collectors.toList());
    }

    // ─── Sorting ──────────────────────────────────────────────────────────────────

    /** Returns all expenses sorted by date ascending (oldest first). */
    public List<Expense> sortByDate() {
        return expenses.stream()
                       .sorted(Comparator.comparing(Expense::getDate))
                       .collect(Collectors.toList());
    }

    /** Returns all expenses sorted by date descending (newest first). */
    public List<Expense> sortByDateDesc() {
        return expenses.stream()
                       .sorted(Comparator.comparing(Expense::getDate).reversed())
                       .collect(Collectors.toList());
    }

    /** Returns all expenses sorted by amount ascending. */
    public List<Expense> sortByAmountAsc() {
        return expenses.stream()
                       .sorted(Comparator.comparingDouble(Expense::getAmount))
                       .collect(Collectors.toList());
    }

    /** Returns all expenses sorted by amount descending (most expensive first). */
    public List<Expense> sortByAmount() {
        return expenses.stream()
                       .sorted(Comparator.comparingDouble(Expense::getAmount).reversed())
                       .collect(Collectors.toList());
    }

    // ─── Aggregation & Summary ────────────────────────────────────────────────────

    /** Returns the total amount spent across all expenses. */
    public double getTotalSpent() {
        return expenses.stream().mapToDouble(Expense::getAmount).sum();
    }

    /** Returns total spent in a specific month/year. */
    public double getMonthlyTotal(int month, int year) {
        return filterByMonth(month, year).stream()
                                         .mapToDouble(Expense::getAmount)
                                         .sum();
    }

    /** Returns a map of Category → Total Amount spent per category (all time). */
    public Map<String, Double> getTotalByCategory() {
        return expenses.stream()
                       .collect(Collectors.groupingBy(
                           Expense::getCategory,
                           Collectors.summingDouble(Expense::getAmount)
                       ));
    }

    /** Returns category totals for a specific month/year. */
    public Map<String, Double> getMonthlyCategoryTotals(int month, int year) {
        return filterByMonth(month, year).stream()
                .collect(Collectors.groupingBy(
                    Expense::getCategory,
                    Collectors.summingDouble(Expense::getAmount)
                ));
    }

    /** Returns the last N expenses, newest first. */
    public List<Expense> getRecentExpenses(int n) {
        return expenses.stream()
                       .sorted(Comparator.comparing(Expense::getDate).reversed()
                           .thenComparingInt(Expense::getId).reversed())
                       .limit(n)
                       .collect(Collectors.toList());
    }

    // ─── Budget Management ────────────────────────────────────────────────────────

    /**
     * Sets a spending limit for a specific category and persists it to SQLite.
     *
     * @param category Category name
     * @param limit    Maximum allowed spending amount
     */
    public void setBudget(String category, double limit) {
        budgetLimits.put(category, limit);
        storage.saveBudget(category, limit, userId);
    }

    /**
     * Removes a category budget from memory and SQLite.
     *
     * @param category Category whose budget to delete
     */
    public void removeBudget(String category) {
        budgetLimits.remove(category);
        storage.deleteBudget(category, userId);
    }

    /** Returns the current budget limits map (unmodifiable view). */
    public Map<String, Double> getBudgetLimits() {
        return Collections.unmodifiableMap(budgetLimits);
    }

    /**
     * Checks each category's total spending against its budget limit.
     *
     * @return List of warning strings for categories that have exceeded their budget
     */
    public List<String> checkBudgetWarnings() {
        Map<String, Double> totals = getTotalByCategory();
        return budgetLimits.entrySet().stream()
                           .filter(entry -> {
                               double spent = totals.getOrDefault(entry.getKey(), 0.0);
                               return spent > entry.getValue();
                           })
                           .map(entry -> {
                               double spent = totals.getOrDefault(entry.getKey(), 0.0);
                               return String.format(
                                   "⚠ OVER BUDGET — %s: Spent ₹%.2f / Limit ₹%.2f (Over by ₹%.2f)",
                                   entry.getKey(), spent, entry.getValue(), spent - entry.getValue());
                           })
                           .collect(Collectors.toList());
    }

    // ─── Monthly Summary ──────────────────────────────────────────────────────────

    /**
     * Generates a monthly summary for the specified month and year.
     * (Identical logic to Tier 2 console version.)
     */
    public String getMonthlySummary(int month, int year) {
        List<Expense> monthly = filterByMonth(month, year);
        if (monthly.isEmpty()) {
            return "No expenses recorded for " + month + "/" + year + ".";
        }
        double total = monthly.stream().mapToDouble(Expense::getAmount).sum();
        Map<String, Double> byCategory = monthly.stream()
            .collect(Collectors.groupingBy(Expense::getCategory,
                                           Collectors.summingDouble(Expense::getAmount)));
        String topCategory = byCategory.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(e -> e.getKey() + " (\u20b9" + String.format("%.2f", e.getValue()) + ")")
            .orElse("N/A");
        Expense biggest = monthly.stream()
            .max(Comparator.comparingDouble(Expense::getAmount))
            .orElse(null);
        String biggestStr = biggest != null
            ? biggest.getTitle() + " — \u20b9" + String.format("%.2f", biggest.getAmount())
            : "N/A";
        return String.format("""
            Monthly Summary: %02d/%d
            Total Spent     : \u20b9%.2f
            Top Category    : %s
            Biggest Expense : %s
            Transactions    : %d""",
            month, year, total, topCategory, biggestStr, monthly.size());
    }

    // ─── Export ───────────────────────────────────────────────────────────────────

    /**
     * Exports the given list of expenses to a CSV file at the given path.
     *
     * @param expensesToExport Expenses to write
     * @param filePath         Absolute or relative output file path
     */
    public void exportToCSV(List<Expense> expensesToExport, String filePath) {
        storage.exportToCSV(filePath, expensesToExport);
    }

    // ─── Internal Helpers ─────────────────────────────────────────────────────────

    /**
     * No-op for SQLite — each individual CRUD method already persists immediately.
     * Kept to avoid breaking any code that calls save().
     */
    public void save() {
        // SQLite auto-commits each statement; nothing to do here.
    }

    /** Returns the logged-in user's id. */
    public int getUserId() {
        return userId;
    }
}
