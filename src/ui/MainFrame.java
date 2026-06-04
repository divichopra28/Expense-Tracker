package ui;

import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

/**
 * MainFrame — the primary application window.
 * Layout: fixed left sidebar (220px) + right CardLayout content area.
 * Navigation buttons in the sidebar switch between panels.
 * The logged-in username is shown at the bottom of the sidebar.
 */
public class MainFrame extends JFrame {

    // ─── Card names ───────────────────────────────────────────────────────────────
    private static final String CARD_DASHBOARD = "Dashboard";
    private static final String CARD_EXPENSES  = "Expenses";
    private static final String CARD_BUDGET    = "Budget";
    private static final String CARD_SEARCH    = "Search";
    private static final String CARD_EXPORT    = "Export";

    private final ExpenseService service;
    private final String         loggedInUser;

    // ─── Layout ───────────────────────────────────────────────────────────────────
    private CardLayout  cardLayout;
    private JPanel      contentArea;

    // ─── Sidebar nav buttons ──────────────────────────────────────────────────────
    private RoundedButton[] navButtons;
    private String          activeCard = CARD_DASHBOARD;

    // ─── Panels ───────────────────────────────────────────────────────────────────
    private DashboardPanel dashboardPanel;
    private SearchPanel    searchPanel;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public MainFrame(ExpenseService service, String loggedInUser) {
        this.service       = service;
        this.loggedInUser  = loggedInUser;

        setTitle("💰 Expense Tracker");
        setSize(1100, 700);
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // App icon
        try {
            URL iconUrl = getClass().getResource("/icon.png");
            if (iconUrl != null) setIconImage(new ImageIcon(iconUrl).getImage());
        } catch (Exception ignored) {}

        // Global shutdown hook
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                db.DatabaseManager.getInstance().close();
            }
        });

        buildUI();
        showCard(CARD_DASHBOARD);
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.APP_BG);
        setContentPane(root);

        root.add(buildSidebar(),     BorderLayout.WEST);
        root.add(buildContentArea(), BorderLayout.CENTER);
    }

    // ─── Sidebar ─────────────────────────────────────────────────────────────────

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(0x1E1E2E),
                    0, getHeight(), new Color(0x16213E));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setLayout(new BorderLayout());

        // ── Logo area ─────────────────────────────────────────────────────────────
        JPanel logoPanel = new JPanel();
        logoPanel.setOpaque(false);
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));
        logoPanel.setBorder(BorderFactory.createEmptyBorder(30, 20, 20, 20));

        JLabel logo = new JLabel("💰 Expense Tracker");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(LEFT_ALIGNMENT);

        JLabel version = new JLabel("v2.0 — SQLite Edition");
        version.setFont(Theme.FONT_CAPTION);
        version.setForeground(new Color(0xAAAAAA));
        version.setAlignmentX(LEFT_ALIGNMENT);

        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(0x3A3A5A));
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        logoPanel.add(logo);
        logoPanel.add(Box.createVerticalStrut(4));
        logoPanel.add(version);
        logoPanel.add(Box.createVerticalStrut(20));
        logoPanel.add(sep);

        // ── Nav buttons ───────────────────────────────────────────────────────────
        String[][] nav = {
            {CARD_DASHBOARD, "🏠  Dashboard"},
            {CARD_EXPENSES,  "💳  Expenses"},
            {CARD_BUDGET,    "🎯  Budget"},
            {CARD_SEARCH,    "🔍  Search"},
            {CARD_EXPORT,    "📤  Export"}
        };

        JPanel navPanel = new JPanel();
        navPanel.setOpaque(false);
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        navButtons = new RoundedButton[nav.length];
        for (int i = 0; i < nav.length; i++) {
            final String card  = nav[i][0];
            final String label = nav[i][1];

            // Custom sidebar button — transparent background, white text, active = accent
            RoundedButton btn = new RoundedButton(label,
                new Color(0, 0, 0, 0), Color.WHITE, 8);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            btn.setHorizontalAlignment(SwingConstants.LEFT);
            btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            btn.addActionListener(e -> showCard(card));
            navButtons[i] = btn;
            navPanel.add(btn);
            navPanel.add(Box.createVerticalStrut(4));
        }

        // ── Bottom: username + exit ───────────────────────────────────────────────
        JPanel bottomPanel = new JPanel();
        bottomPanel.setOpaque(false);
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 20, 14));

        JSeparator sep2 = new JSeparator();
        sep2.setForeground(new Color(0x3A3A5A));
        sep2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        JLabel userLabel = new JLabel("👤 " + loggedInUser);
        userLabel.setFont(Theme.FONT_SMALL);
        userLabel.setForeground(new Color(0xBBBBBB));
        userLabel.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton exitBtn = new RoundedButton("⏻  Exit",
            new Color(0xEF5350), Color.WHITE, 8);
        exitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        exitBtn.addActionListener(e -> {
            db.DatabaseManager.getInstance().close();
            System.exit(0);
        });

        bottomPanel.add(sep2);
        bottomPanel.add(Box.createVerticalStrut(10));
        bottomPanel.add(userLabel);
        bottomPanel.add(Box.createVerticalStrut(8));
        bottomPanel.add(exitBtn);

        // ── Assemble sidebar ──────────────────────────────────────────────────────
        sidebar.add(logoPanel,   BorderLayout.NORTH);
        sidebar.add(navPanel,    BorderLayout.CENTER);
        sidebar.add(bottomPanel, BorderLayout.SOUTH);

        return sidebar;
    }

    // ─── Content Area ─────────────────────────────────────────────────────────────

    private JPanel buildContentArea() {
        cardLayout  = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(Theme.APP_BG);

        // Build all panels
        dashboardPanel = new DashboardPanel(service, loggedInUser);

        // Expense panel notifies dashboard on change
        ExpensePanel expensePanel = new ExpensePanel(service, () ->
            SwingUtilities.invokeLater(dashboardPanel::refreshData));

        BudgetPanel  budgetPanel  = new BudgetPanel(service);
        searchPanel               = new SearchPanel(service);
        ExportPanel  exportPanel  = new ExportPanel(service, searchPanel::getLastResults);

        contentArea.add(dashboardPanel, CARD_DASHBOARD);
        contentArea.add(expensePanel,   CARD_EXPENSES);
        contentArea.add(budgetPanel,    CARD_BUDGET);
        contentArea.add(searchPanel,    CARD_SEARCH);
        contentArea.add(exportPanel,    CARD_EXPORT);

        return contentArea;
    }

    // ─── Navigation ───────────────────────────────────────────────────────────────

    private void showCard(String card) {
        activeCard = card;
        cardLayout.show(contentArea, card);

        // Update button highlighting
        String[] cardNames = {
            CARD_DASHBOARD, CARD_EXPENSES, CARD_BUDGET,
            CARD_SEARCH,   CARD_EXPORT
        };
        for (int i = 0; i < navButtons.length; i++) {
            boolean active = cardNames[i].equals(card);
            if (active) {
                navButtons[i].withBackground(Theme.ACCENT).withForeground(Color.WHITE);
            } else {
                navButtons[i].withBackground(new Color(0, 0, 0, 0)).withForeground(Color.WHITE);
            }
        }
        setTitle("💰 Expense Tracker — " + card);
    }

    /** Called by ExpensePanel to refresh the dashboard after any data mutation. */
    public void refreshDashboard() {
        dashboardPanel.refreshData();
    }
}
