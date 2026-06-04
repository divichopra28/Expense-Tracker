package ui;

import service.UserService;
import storage.ExpenseStorage;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.prefs.Preferences;

/**
 * LoginFrame — the application entry point displayed before MainFrame.
 * Provides login and a "Register" dialog with validation.
 * Remembers the last typed username using java.util.prefs.Preferences.
 */
public class LoginFrame extends JFrame {

    private static final Preferences PREFS =
        Preferences.userNodeForPackage(LoginFrame.class);

    private final UserService    userService;
    private final ExpenseStorage storage;

    // ─── Form fields ──────────────────────────────────────────────────────────────
    private JTextField     usernameField;
    private JPasswordField passwordField;
    private JLabel         errorLabel;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public LoginFrame(UserService userService, ExpenseStorage storage) {
        this.userService = userService;
        this.storage     = storage;

        setTitle("Expense Tracker — Sign In");
        setSize(440, 540);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);

        buildUI();

        // Pre-fill remembered username
        String lastUser = PREFS.get("lastUsername", "");
        if (!lastUser.isEmpty()) {
            usernameField.setText(lastUser);
            passwordField.requestFocusInWindow();
        }
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        // Gradient background panel
        JPanel bg = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(0x1E1E2E),
                    getWidth(), getHeight(), new Color(0x2D2455));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        bg.setLayout(new GridBagLayout());
        setContentPane(bg);

        // ── Card ──────────────────────────────────────────────────────────────────
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 245));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(36, 40, 36, 40));
        card.setPreferredSize(new Dimension(360, 460));

        // Logo / title
        JLabel logo = new JLabel("💰 Expense Tracker");
        logo.setFont(Theme.FONT_LOGO);
        logo.setForeground(Theme.TEXT_DARK);
        logo.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in to your account");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        // Username field
        JLabel userLabel = makeLabel("Username");
        usernameField = makeTextField("Enter your username");

        // Password field
        JLabel passLabel = makeLabel("Password");
        passwordField = new JPasswordField();
        stylePasswordField(passwordField, "Enter your password");

        // Error label (hidden by default)
        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(CENTER_ALIGNMENT);

        // Login button
        RoundedButton loginBtn = new RoundedButton("Sign In");
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginBtn.setAlignmentX(CENTER_ALIGNMENT);
        loginBtn.addActionListener(e -> attemptLogin());

        // Register link
        JButton registerLink = new JButton("<html><u>Don't have an account? Register</u></html>");
        registerLink.setFont(Theme.FONT_SMALL);
        registerLink.setForeground(Theme.ACCENT);
        registerLink.setBorderPainted(false);
        registerLink.setContentAreaFilled(false);
        registerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        registerLink.setAlignmentX(CENTER_ALIGNMENT);
        registerLink.addActionListener(e -> showRegisterDialog());

        // Enter key triggers login
        KeyAdapter enterKey = new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) attemptLogin();
            }
        };
        usernameField.addKeyListener(enterKey);
        passwordField.addKeyListener(enterKey);

        // Assemble card
        card.add(logo);
        card.add(Box.createVerticalStrut(6));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(28));
        card.add(userLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(16));
        card.add(passLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(10));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(12));
        card.add(registerLink);

        bg.add(card);
    }

    // ─── Actions ──────────────────────────────────────────────────────────────────

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter both username and password.");
            return;
        }

        // Run on background thread to avoid blocking EDT
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() {
                return userService.login(username, password);
            }
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    int userId = get();
                    if (userId > 0) {
                        // Remember username
                        PREFS.put("lastUsername", username);
                        // Launch main app
                        service.ExpenseService service =
                            new service.ExpenseService(storage, userId);
                        SwingUtilities.invokeLater(() -> {
                            new MainFrame(service, username).setVisible(true);
                            LoginFrame.this.dispose();
                        });
                    } else {
                        showError("Invalid username or password.");
                        passwordField.setText("");
                        passwordField.requestFocusInWindow();
                    }
                } catch (Exception ex) {
                    showError("Login error: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void showRegisterDialog() {
        RegisterDialog dialog = new RegisterDialog(this, userService);
        dialog.setVisible(true);
        String registered = dialog.getRegisteredUsername();
        if (registered != null) {
            usernameField.setText(registered);
            passwordField.setText("");
            passwordField.requestFocusInWindow();
            showError(""); // clear any error
        }
    }

    private void showError(String msg) {
        errorLabel.setText(msg.isEmpty() ? " " : msg);
    }

    // ─── UI Helpers ───────────────────────────────────────────────────────────────

    private JLabel makeLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_BOLD);
        lbl.setForeground(Theme.TEXT_DARK);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        return lbl;
    }

    private JTextField makeTextField(String placeholder) {
        JTextField tf = new JTextField();
        styleTextField(tf, placeholder);
        return tf;
    }

    private void styleTextField(JTextField tf, String placeholder) {
        tf.setFont(Theme.FONT_PLAIN);
        tf.setForeground(Theme.TEXT_DARK);
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        // Placeholder
        tf.putClientProperty("JTextField.placeholderText", placeholder);
        tf.setToolTipText(placeholder);
    }

    private void stylePasswordField(JPasswordField pf, String placeholder) {
        pf.setFont(Theme.FONT_PLAIN);
        pf.setForeground(Theme.TEXT_DARK);
        pf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        pf.setAlignmentX(LEFT_ALIGNMENT);
        pf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        pf.setToolTipText(placeholder);
    }

    // ─── Inner Dialog: Register ───────────────────────────────────────────────────

    /**
     * Modal dialog for creating a new account.
     * Shows inline validation for mismatched passwords and taken usernames.
     */
    static class RegisterDialog extends JDialog {

        private JTextField     regUsernameField;
        private JPasswordField regPasswordField;
        private JPasswordField regConfirmField;
        private JLabel         regErrorLabel;
        private String         registeredUsername = null;

        RegisterDialog(Frame parent, UserService us) {
            super(parent, "Create Account", true);
            setSize(380, 420);
            setResizable(false);
            setLocationRelativeTo(parent);
            buildUI(us);
        }

        private void buildUI(UserService us) {
            JPanel root = new JPanel();
            root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
            root.setBorder(BorderFactory.createEmptyBorder(30, 36, 30, 36));
            root.setBackground(Color.WHITE);

            JLabel title = new JLabel("Create Account");
            title.setFont(Theme.FONT_TITLE);
            title.setForeground(Theme.TEXT_DARK);
            title.setAlignmentX(CENTER_ALIGNMENT);

            regUsernameField = new JTextField();
            styleField(regUsernameField);
            regPasswordField = new JPasswordField();
            styleField(regPasswordField);
            regConfirmField  = new JPasswordField();
            styleField(regConfirmField);

            regErrorLabel = new JLabel(" ");
            regErrorLabel.setFont(Theme.FONT_SMALL);
            regErrorLabel.setForeground(Theme.DANGER);
            regErrorLabel.setAlignmentX(CENTER_ALIGNMENT);

            RoundedButton registerBtn = new RoundedButton("Create Account");
            registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            registerBtn.setAlignmentX(CENTER_ALIGNMENT);
            registerBtn.addActionListener(e -> {
                String u  = regUsernameField.getText().trim();
                String p  = new String(regPasswordField.getPassword());
                String p2 = new String(regConfirmField.getPassword());

                if (u.isEmpty() || p.isEmpty()) {
                    regErrorLabel.setText("All fields are required.");
                    return;
                }
                if (u.length() < 3) {
                    regErrorLabel.setText("Username must be at least 3 characters.");
                    return;
                }
                if (p.length() < 6) {
                    regErrorLabel.setText("Password must be at least 6 characters.");
                    return;
                }
                if (!p.equals(p2)) {
                    regErrorLabel.setText("Passwords do not match.");
                    return;
                }
                if (us.register(u, p)) {
                    registeredUsername = u;
                    JOptionPane.showMessageDialog(this,
                        "Account created! Please sign in.", "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } else {
                    regErrorLabel.setText("Username already taken. Try another.");
                }
            });

            RoundedButton cancelBtn = new RoundedButton("Cancel",
                Theme.BORDER, Theme.TEXT_DARK, Theme.RADIUS);
            cancelBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            cancelBtn.setAlignmentX(CENTER_ALIGNMENT);
            cancelBtn.addActionListener(e -> dispose());

            root.add(title);
            root.add(Box.createVerticalStrut(20));
            root.add(fieldLabel("Username"));
            root.add(Box.createVerticalStrut(4));
            root.add(regUsernameField);
            root.add(Box.createVerticalStrut(12));
            root.add(fieldLabel("Password (min 6 chars)"));
            root.add(Box.createVerticalStrut(4));
            root.add(regPasswordField);
            root.add(Box.createVerticalStrut(12));
            root.add(fieldLabel("Confirm Password"));
            root.add(Box.createVerticalStrut(4));
            root.add(regConfirmField);
            root.add(Box.createVerticalStrut(8));
            root.add(regErrorLabel);
            root.add(Box.createVerticalStrut(8));
            root.add(registerBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(cancelBtn);

            setContentPane(root);
        }

        private JLabel fieldLabel(String text) {
            JLabel l = new JLabel(text);
            l.setFont(Theme.FONT_BOLD);
            l.setForeground(Theme.TEXT_DARK);
            l.setAlignmentX(LEFT_ALIGNMENT);
            return l;
        }

        private void styleField(JTextField tf) {
            tf.setFont(Theme.FONT_PLAIN);
            tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            tf.setAlignmentX(LEFT_ALIGNMENT);
            tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
        }

        /** Returns the newly registered username, or null if dialog was cancelled. */
        public String getRegisteredUsername() {
            return registeredUsername;
        }
    }
}
