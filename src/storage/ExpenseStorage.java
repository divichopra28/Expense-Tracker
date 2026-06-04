package storage;

import db.DatabaseManager;
import model.Expense;

import java.io.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * SQLite-backed persistence for Expense records and Budget limits.
 * Replaces the previous CSV-based implementation.
 * All write operations use PreparedStatements to prevent SQL injection.
 */
public class ExpenseStorage {

    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    // ─── Connection Helper ────────────────────────────────────────────────────────

    private Connection conn() {
        return DatabaseManager.getInstance().getConnection();
    }

    // ─── Expense CRUD ─────────────────────────────────────────────────────────────

    /**
     * Inserts a new expense into SQLite for the given user.
     * The auto-generated id is written back into the Expense object.
     *
     * @param e      Expense to insert (id field will be updated)
     * @param userId Owner of this expense record
     */
    public void insertExpense(Expense e, int userId) {
        String sql = """
            INSERT INTO expenses (user_id, title, amount, category, date)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, e.getTitle());
            ps.setDouble(3, e.getAmount());
            ps.setString(4, e.getCategory());
            ps.setString(5, e.getDate().format(DATE_FMT));
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                e.setId(keys.getInt(1));
            }
        } catch (SQLException ex) {
            System.err.println("[Storage] insertExpense failed: " + ex.getMessage());
        }
    }

    /**
     * Updates all mutable fields of an existing expense row.
     *
     * @param e Expense with updated fields; id must match an existing row
     */
    public void updateExpense(Expense e) {
        String sql = "UPDATE expenses SET title=?, amount=?, category=?, date=? WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, e.getTitle());
            ps.setDouble(2, e.getAmount());
            ps.setString(3, e.getCategory());
            ps.setString(4, e.getDate().format(DATE_FMT));
            ps.setInt(5, e.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("[Storage] updateExpense failed: " + ex.getMessage());
        }
    }

    /**
     * Deletes an expense record by its primary key.
     *
     * @param id Id of the expense to remove
     */
    public void deleteExpense(int id) {
        String sql = "DELETE FROM expenses WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("[Storage] deleteExpense failed: " + ex.getMessage());
        }
    }

    /**
     * Retrieves all expenses belonging to the specified user, ordered by id.
     *
     * @param userId The user whose expenses to load
     * @return List of Expense objects (never null)
     */
    public List<Expense> getAllExpenses(int userId) {
        List<Expense> list = new ArrayList<>();
        String sql = """
            SELECT id, title, amount, category, date
            FROM expenses
            WHERE user_id = ?
            ORDER BY id
        """;
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Expense(
                    rs.getInt("id"),
                    rs.getString("title"),
                    rs.getDouble("amount"),
                    rs.getString("category"),
                    LocalDate.parse(rs.getString("date"), DATE_FMT)
                ));
            }
        } catch (SQLException ex) {
            System.err.println("[Storage] getAllExpenses failed: " + ex.getMessage());
        }
        return list;
    }

    // ─── Budget CRUD ──────────────────────────────────────────────────────────────

    /**
     * Inserts or replaces the budget limit for a category.
     *
     * @param category Category name (case-sensitive)
     * @param limit    Maximum allowed spending for that category
     * @param userId   Owner of this budget
     */
    public void saveBudget(String category, double limit, int userId) {
        String sql = """
            INSERT OR REPLACE INTO budgets (user_id, category, limit_amount)
            VALUES (?, ?, ?)
        """;
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, category);
            ps.setDouble(3, limit);
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("[Storage] saveBudget failed: " + ex.getMessage());
        }
    }

    /**
     * Deletes a budget entry for a specific category and user.
     *
     * @param category Category whose budget to remove
     * @param userId   Owner of the budget
     */
    public void deleteBudget(String category, int userId) {
        String sql = "DELETE FROM budgets WHERE user_id=? AND category=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, category);
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("[Storage] deleteBudget failed: " + ex.getMessage());
        }
    }

    /**
     * Returns all budget limits for a user as a LinkedHashMap (insertion order preserved).
     *
     * @param userId The user whose budgets to load
     * @return Map of category → limit_amount
     */
    public Map<String, Double> getAllBudgets(int userId) {
        Map<String, Double> budgets = new LinkedHashMap<>();
        String sql = "SELECT category, limit_amount FROM budgets WHERE user_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                budgets.put(rs.getString("category"), rs.getDouble("limit_amount"));
            }
        } catch (SQLException ex) {
            System.err.println("[Storage] getAllBudgets failed: " + ex.getMessage());
        }
        return budgets;
    }

    // ─── CSV Export ───────────────────────────────────────────────────────────────

    /**
     * Writes a list of expenses to a CSV file at the given path.
     *
     * @param filePath Absolute or relative path for the output file
     * @param expenses Expenses to write
     */
    public void exportToCSV(String filePath, List<Expense> expenses) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("id,title,amount,category,date");
            writer.newLine();
            for (Expense e : expenses) {
                writer.write(String.join(",",
                    String.valueOf(e.getId()),
                    "\"" + e.getTitle().replace("\"", "\"\"") + "\"",
                    String.format("%.2f", e.getAmount()),
                    e.getCategory(),
                    e.getDate().format(DATE_FMT)
                ));
                writer.newLine();
            }
            System.out.println("[Storage] Exported " + expenses.size() + " rows to " + filePath);
        } catch (IOException ex) {
            System.err.println("[Storage] exportToCSV failed: " + ex.getMessage());
        }
    }

    // ─── Legacy compatibility stubs (kept so existing code still compiles) ────────

    /** @deprecated Use getAllExpenses(userId) instead. */
    @Deprecated
    public List<Expense> loadExpenses() {
        return getAllExpenses(1);
    }

    /** @deprecated No-op for SQLite storage; individual CRUD methods persist immediately. */
    @Deprecated
    public void saveExpenses(List<Expense> expenses) {
        // No action needed — SQLite persists on each insert/update/delete
    }

    /** @deprecated Use exportToCSV(filePath, expenses) instead. */
    @Deprecated
    public void exportToFile(List<Expense> expenses, String filename) {
        exportToCSV(filename, expenses);
    }
}
