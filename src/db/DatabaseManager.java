package db;

import java.sql.*;

/**
 * Singleton database manager for SQLite via JDBC.
 * Initialises the expenses.db file and all required tables on first access.
 */
public class DatabaseManager {

    private static final String DB_URL = "jdbc:sqlite:expenses.db";
    private static DatabaseManager instance;
    private Connection connection;

    // ─── Singleton ────────────────────────────────────────────────────────────────

    private DatabaseManager() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            connection.setAutoCommit(true);
            // Enable WAL mode for better concurrency
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL;");
                stmt.execute("PRAGMA foreign_keys=ON;");
            }
            initializeTables();
            System.out.println("[DB] Connected to expenses.db");
        } catch (ClassNotFoundException e) {
            fatalError("sqlite-jdbc driver not found on classpath.\n" +
                       "Please place sqlite-jdbc-3.x.x.jar in the /lib folder.\n" + e.getMessage());
        } catch (SQLException e) {
            fatalError("Cannot open database: " + e.getMessage());
        }
    }

    /** Returns the singleton instance, creating it on first call. */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // ─── Connection ───────────────────────────────────────────────────────────────

    /** Returns the live SQLite connection. */
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(DB_URL);
                System.out.println("[DB] Re-opened connection.");
            }
        } catch (SQLException e) {
            fatalError("Failed to re-open database connection: " + e.getMessage());
        }
        return connection;
    }

    // ─── Schema Initialisation ────────────────────────────────────────────────────

    private void initializeTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            // Users table
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    username      TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL
                )
            """);

            // Expenses table (with user_id for multi-user support)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS expenses (
                    id        INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id   INTEGER NOT NULL,
                    title     TEXT    NOT NULL,
                    amount    REAL    NOT NULL,
                    category  TEXT    NOT NULL,
                    date      TEXT    NOT NULL
                )
            """);

            // Budgets table (composite PK: user + category)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS budgets (
                    user_id      INTEGER NOT NULL,
                    category     TEXT    NOT NULL,
                    limit_amount REAL    NOT NULL,
                    PRIMARY KEY (user_id, category)
                )
            """);
        }
        System.out.println("[DB] Tables verified / created.");
    }

    // ─── Shutdown ──────────────────────────────────────────────────────────────────

    /** Closes the database connection gracefully. */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error closing connection: " + e.getMessage());
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────────

    private void fatalError(String message) {
        System.err.println("[DB] FATAL: " + message);
        javax.swing.JOptionPane.showMessageDialog(null,
            message, "Database Error", javax.swing.JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }
}
