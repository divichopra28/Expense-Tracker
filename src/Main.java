import db.DatabaseManager;
import service.UserService;
import storage.ExpenseStorage;
import ui.LoginFrame;
import ui.Theme;

import javax.swing.*;
import java.awt.*;

/**
 * Main — application entry point for the Expense Tracker GUI.
 *
 * Flow:
 *  1. Set up a global uncaught-exception handler (shows a user-friendly dialog).
 *  2. Initialise the SQLite database (creates expenses.db + tables if needed).
 *  3. Apply the FlatLaf look-and-feel (falls back to System L&F if JAR is absent).
 *  4. Apply the global Segoe UI font via UIManager.
 *  5. Launch LoginFrame on the Event Dispatch Thread.
 */
public class Main {

    public static void main(String[] args) {

        // ── 1. Global uncaught-exception handler ──────────────────────────────────
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            System.err.println("[Main] Uncaught exception on thread " + thread.getName());
            throwable.printStackTrace();
            SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(
                    null,
                    "An unexpected error occurred:\n" + throwable.getMessage()
                        + "\n\nSee console for details.",
                    "Application Error",
                    JOptionPane.ERROR_MESSAGE
                )
            );
        });

        // ── 2. Initialise database (off EDT — safe here since nothing is on EDT yet)
        DatabaseManager.getInstance();

        // ── 3–5. Apply L&F, font, and launch UI on the EDT ───────────────────────
        SwingUtilities.invokeLater(() -> {

            // Try FlatLaf
            try {
                UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
                System.out.println("[Main] FlatLaf applied.");
            } catch (Exception e1) {
                System.out.println("[Main] FlatLaf not found — using System L&F.");
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e2) {
                    // Use default Swing look
                }
            }

            // Apply Segoe UI globally
            Theme.applyGlobalFont();

            // Configure a few global UI defaults for a cleaner look
            UIManager.put("Button.arc",            8);
            UIManager.put("TextComponent.arc",     6);
            UIManager.put("ScrollBar.thumbArc",    4);
            UIManager.put("ScrollBar.width",       8);
            UIManager.put("TabbedPane.selectedBackground", Theme.ACCENT);
            UIManager.put("ProgressBar.arc",       4);

            // Launch Login
            LoginFrame loginFrame = new LoginFrame(new UserService(), new ExpenseStorage());
            loginFrame.setVisible(true);
        });
    }
}
