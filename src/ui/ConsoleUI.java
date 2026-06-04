package ui;

import model.Expense;
import service.ExpenseService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * ConsoleUI handles all user interaction for the Expense Tracker.
 * It is responsible ONLY for displaying menus, reading input,
 * validating it, and delegating to ExpenseService.
 */
public class ConsoleUI {

    // Number of expenses shown per page in paginated view
    private static final int PAGE_SIZE = 10;

    // Date format expected from the user (dd-MM-yyyy)
    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final ExpenseService service;
    private final Scanner scanner;

    /**
     * Constructor.
     *
     * @param service The ExpenseService to delegate all operations to
     */
    public ConsoleUI(ExpenseService service) {
        this.service = service;
        this.scanner = new Scanner(System.in);
    }

    // ─── Main Loop ────────────────────────────────────────────────────────────────

    /**
     * Launches the main menu loop.
     * Runs until the user chooses to exit (option 13).
     */
    public void start() {
        printBanner();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case  1 -> handleAddExpense();
                case  2 -> handleViewAll();
                case  3 -> handleEditExpense();
                case  4 -> handleDeleteExpense();
                case  5 -> handleFilterByCategory();
                case  6 -> handleFilterByMonth();
                case  7 -> handleSearchByKeyword();
                case  8 -> handleSort();
                case  9 -> handleSetBudget();
                case 10 -> handleBudgetWarnings();
                case 11 -> handleMonthlySummary();
                case 12 -> handleExportToCSV();
                case 13 -> {
                    service.save();
                    printLine();
                    System.out.println("  Goodbye! Your data has been saved.");
                    printLine();
                    running = false;
                }
                default -> System.out.println("  ✘ Invalid choice. Please enter 1–13.");
            }
        }
    }

    // ─── Menu Display ─────────────────────────────────────────────────────────────

    /** Displays the ASCII banner on startup. */
    private void printBanner() {
        System.out.println("""
            ╔══════════════════════════════════════════════╗
            ║        💰  EXPENSE TRACKER  💰               ║
            ║       Console-based | CSV Persistence        ║
            ╚══════════════════════════════════════════════╝
            """);
    }

    /** Prints the numbered main menu. */
    private void printMenu() {
        printLine();
        System.out.println("""
             1.  Add Expense
             2.  View All Expenses (paginated)
             3.  Edit Expense (by ID)
             4.  Delete Expense (by ID)
             5.  Filter by Category
             6.  Filter by Month / Year
             7.  Search by Keyword
             8.  Sort Expenses
             9.  Set Category Budget
            10.  View Budget Warnings
            11.  Monthly Summary Report
            12.  Export to CSV
            13.  Exit""");
        printLine();
    }

    /** Prints a simple divider line. */
    private void printLine() {
        System.out.println("  ────────────────────────────────────────────────");
    }

    // ─── Feature Handlers ─────────────────────────────────────────────────────────

    /** Handler for adding a new expense. */
    private void handleAddExpense() {
        System.out.println("\n  ── Add New Expense ──");

        String title    = readNonEmptyString("  Title      : ");
        double amount   = readPositiveDouble("  Amount (₹) : ");
        String category = readNonEmptyString("  Category   : ");
        LocalDate date  = readDate("  Date (dd-MM-yyyy) : ");

        // ID will be auto-assigned by the service
        Expense e = new Expense(0, title, amount, category, date);
        service.addExpense(e);
    }

    /** Handler for viewing all expenses with pagination. */
    private void handleViewAll() {
        List<Expense> all = service.getAllExpenses();

        if (all.isEmpty()) {
            System.out.println("\n  No expenses found.");
            return;
        }

        int totalPages = (int) Math.ceil((double) all.size() / PAGE_SIZE);
        int currentPage = 1;

        while (true) {
            printExpensePage(all, currentPage, totalPages);

            if (totalPages <= 1) break;

            System.out.print("  [N]ext  [P]rev  [Q]uit  > ");
            String input = scanner.nextLine().trim().toUpperCase();

            switch (input) {
                case "N" -> { if (currentPage < totalPages)  currentPage++; }
                case "P" -> { if (currentPage > 1)           currentPage--; }
                case "Q" -> { return; }
                default  -> System.out.println("  ✘ Use N, P, or Q.");
            }
        }
    }

    /**
     * Renders a single page of expenses.
     *
     * @param all         Full list of expenses
     * @param page        1-based page number to display
     * @param totalPages  Total number of pages
     */
    private void printExpensePage(List<Expense> all, int page, int totalPages) {
        int from = (page - 1) * PAGE_SIZE;
        int to   = Math.min(from + PAGE_SIZE, all.size());

        System.out.println("\n  ── Expenses (Page " + page + " of " + totalPages + ") ──");
        System.out.printf("  %-6s %-30s %12s  %-15s %s%n",
            "ID", "Title", "Amount (₹)", "Category", "Date");
        printLine();

        for (int i = from; i < to; i++) {
            Expense e = all.get(i);
            System.out.printf("  %-6d %-30s %12.2f  %-15s %s%n",
                e.getId(), e.getTitle(), e.getAmount(), e.getCategory(),
                e.getDate().format(DATE_FMT));
        }

        System.out.printf("%n  Total: ₹%.2f across %d expense(s)%n",
            service.getTotalSpent(), all.size());
    }

    /** Handler for editing an existing expense. */
    private void handleEditExpense() {
        System.out.println("\n  ── Edit Expense ──");
        int id = readInt("  Expense ID to edit: ");

        System.out.println("  (Press ENTER to keep existing value)");

        String newTitle    = readOptionalString("  New Title      : ");
        double newAmount   = readOptionalDouble("  New Amount (₹) [0 to skip]: ");
        String newCategory = readOptionalString("  New Category   : ");
        LocalDate newDate  = readOptionalDate("  New Date (dd-MM-yyyy) [ENTER to skip]: ");

        service.editExpense(id, newTitle, newAmount, newCategory, newDate);
    }

    /** Handler for deleting an expense. */
    private void handleDeleteExpense() {
        System.out.println("\n  ── Delete Expense ──");
        int id = readInt("  Expense ID to delete: ");
        service.deleteExpense(id);
    }

    /** Handler for filtering by category. */
    private void handleFilterByCategory() {
        System.out.println("\n  ── Filter by Category ──");
        String category = readNonEmptyString("  Category: ");
        List<Expense> results = service.filterByCategory(category);

        if (results.isEmpty()) {
            System.out.println("  No expenses found in category: " + category);
        } else {
            printExpenseList(results, "Category: " + category);
        }
    }

    /** Handler for filtering by month and year. */
    private void handleFilterByMonth() {
        System.out.println("\n  ── Filter by Month / Year ──");
        int month = readIntInRange("  Month (1–12): ", 1, 12);
        int year  = readIntInRange("  Year (e.g. 2026): ", 2000, 2100);

        List<Expense> results = service.filterByMonth(month, year);

        if (results.isEmpty()) {
            System.out.printf("  No expenses found for %02d/%d.%n", month, year);
        } else {
            printExpenseList(results, "Month: " + month + "/" + year);
        }
    }

    /** Handler for keyword search. */
    private void handleSearchByKeyword() {
        System.out.println("\n  ── Search by Keyword ──");
        String keyword = readNonEmptyString("  Keyword: ");
        List<Expense> results = service.searchByKeyword(keyword);

        if (results.isEmpty()) {
            System.out.println("  No expenses match: \"" + keyword + "\"");
        } else {
            printExpenseList(results, "Search: \"" + keyword + "\"");
        }
    }

    /** Handler for sorting expenses. */
    private void handleSort() {
        System.out.println("\n  ── Sort Expenses ──");
        System.out.println("  1. Sort by Date (ascending)");
        System.out.println("  2. Sort by Amount (descending)");

        int choice = readIntInRange("  Choice: ", 1, 2);
        List<Expense> sorted = (choice == 1)
            ? service.sortByDate()
            : service.sortByAmount();

        String label = (choice == 1) ? "Sorted by Date ↑" : "Sorted by Amount ↓";
        printExpenseList(sorted, label);
    }

    /** Handler for setting a category budget. */
    private void handleSetBudget() {
        System.out.println("\n  ── Set Category Budget ──");
        String category = readNonEmptyString("  Category : ");
        double limit    = readPositiveDouble("  Limit (₹) : ");
        service.setBudget(category, limit);
    }

    /** Handler for viewing budget warnings. */
    private void handleBudgetWarnings() {
        System.out.println("\n  ── Budget Warnings ──");

        Map<String, Double> limits = service.getBudgetLimits();
        if (limits.isEmpty()) {
            System.out.println("  No budgets set yet. Use option 9 to set budgets.");
            return;
        }

        List<String> warnings = service.checkBudgetWarnings();

        if (warnings.isEmpty()) {
            System.out.println("  ✔ All categories are within budget!");
        } else {
            warnings.forEach(w -> System.out.println("  " + w));
        }

        // Also show a summary table of all budgets
        System.out.println();
        Map<String, Double> totals = service.getTotalByCategory();
        System.out.printf("  %-20s %12s %12s %12s%n", "Category", "Spent (₹)", "Limit (₹)", "Status");
        printLine();
        limits.forEach((cat, lim) -> {
            double spent  = totals.getOrDefault(cat, 0.0);
            String status = spent > lim ? "OVER" : "OK";
            System.out.printf("  %-20s %12.2f %12.2f %12s%n", cat, spent, lim, status);
        });
    }

    /** Handler for the monthly summary report. */
    private void handleMonthlySummary() {
        System.out.println("\n  ── Monthly Summary ──");
        int month = readIntInRange("  Month (1–12): ", 1, 12);
        int year  = readIntInRange("  Year (e.g. 2026): ", 2000, 2100);
        System.out.println(service.getMonthlySummary(month, year));
    }

    /** Handler for exporting to CSV. */
    private void handleExportToCSV() {
        System.out.println("\n  ── Export to CSV ──");
        System.out.println("  1. Export all expenses");
        System.out.println("  2. Export filtered by category");
        System.out.println("  3. Export filtered by month/year");

        int choice = readIntInRange("  Choice: ", 1, 3);
        List<Expense> toExport;

        switch (choice) {
            case 2 -> {
                String category = readNonEmptyString("  Category: ");
                toExport = service.filterByCategory(category);
            }
            case 3 -> {
                int month = readIntInRange("  Month (1–12): ", 1, 12);
                int year  = readIntInRange("  Year: ", 2000, 2100);
                toExport  = service.filterByMonth(month, year);
            }
            default -> toExport = service.getAllExpenses();
        }

        String filename = readNonEmptyString("  Output filename (e.g. export.csv): ");
        if (!filename.endsWith(".csv")) filename += ".csv";
        service.exportToCSV(toExport, filename);
    }

    // ─── Display Helpers ──────────────────────────────────────────────────────────

    /**
     * Prints a labeled list of expenses in a formatted table.
     *
     * @param list  Expenses to display
     * @param label Title for this list view
     */
    private void printExpenseList(List<Expense> list, String label) {
        System.out.println("\n  ── " + label + " ──");
        System.out.printf("  %-6s %-30s %12s  %-15s %s%n",
            "ID", "Title", "Amount (₹)", "Category", "Date");
        printLine();

        list.forEach(e -> System.out.printf(
            "  %-6d %-30s %12.2f  %-15s %s%n",
            e.getId(), e.getTitle(), e.getAmount(),
            e.getCategory(), e.getDate().format(DATE_FMT)
        ));

        double total = list.stream().mapToDouble(Expense::getAmount).sum();
        System.out.printf("%n  Showing %d result(s) | Total: ₹%.2f%n", list.size(), total);
    }

    // ─── Input Validation Helpers ──────────────────────────────────────────────────

    /**
     * Reads an integer from the user, prompting until valid input is given.
     */
    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("  ✘ Please enter a valid whole number.");
            }
        }
    }

    /**
     * Reads an integer in a specified inclusive range [min, max].
     */
    private int readIntInRange(String prompt, int min, int max) {
        while (true) {
            int val = readInt(prompt);
            if (val >= min && val <= max) return val;
            System.out.printf("  ✘ Enter a number between %d and %d.%n", min, max);
        }
    }

    /**
     * Reads a positive (> 0) double from the user.
     */
    private double readPositiveDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                double val = Double.parseDouble(input);
                if (val > 0) return val;
                System.out.println("  ✘ Amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("  ✘ Please enter a valid number (e.g. 250.50).");
            }
        }
    }

    /**
     * Reads a non-empty, non-blank string from the user.
     */
    private String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isBlank()) return input;
            System.out.println("  ✘ This field cannot be empty.");
        }
    }

    /**
     * Reads a date in dd-MM-yyyy format, looping until valid.
     */
    private LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return LocalDate.parse(input, DATE_FMT);
            } catch (DateTimeParseException e) {
                System.out.println("  ✘ Invalid date format. Use dd-MM-yyyy (e.g. 09-04-2026).");
            }
        }
    }

    // ── Optional input helpers (used in Edit flow) ────────────────────────────────

    /**
     * Reads an optional string — returns null if the user presses ENTER.
     */
    private String readOptionalString(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        return input.isBlank() ? null : input;
    }

    /**
     * Reads an optional double — returns -1 if user presses ENTER or enters 0.
     */
    private double readOptionalDouble(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        if (input.isBlank()) return -1;
        try {
            double val = Double.parseDouble(input);
            return val > 0 ? val : -1;
        } catch (NumberFormatException e) {
            System.out.println("  ✘ Invalid amount; keeping existing value.");
            return -1;
        }
    }

    /**
     * Reads an optional date — returns null if the user presses ENTER.
     */
    private LocalDate readOptionalDate(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        if (input.isBlank()) return null;
        try {
            return LocalDate.parse(input, DATE_FMT);
        } catch (DateTimeParseException e) {
            System.out.println("  ✘ Invalid date format; keeping existing date.");
            return null;
        }
    }
}
