package ui;

import model.Expense;
import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * DashboardPanel — the home screen shown on startup.
 * Displays four summary cards and a recent‑transactions table.
 * All data refreshes every time this panel becomes visible.
 */
public class DashboardPanel extends JPanel {

    private final ExpenseService service;
    private final String username;

    // ─── Cards ────────────────────────────────────────────────────────────────────
    private JLabel totalSpentValue;
    private JLabel monthSpentValue;
    private JLabel activeBudgetsValue;
    private JLabel transactionCountValue;

    // ─── Recent table ─────────────────────────────────────────────────────────────
    private DefaultTableModel recentTableModel;

    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public DashboardPanel(ExpenseService service, String username) {
        this.service  = service;
        this.username = username;

        setLayout(new BorderLayout(0, Theme.GAP));
        setBackground(Theme.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));

        buildUI();

        // Refresh whenever this panel becomes visible
        addComponentListener(new ComponentAdapter() {
            @Override public void componentShown(ComponentEvent e) {
                refreshData();
            }
        });

        refreshData();
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        // Header
        JLabel header = new JLabel(getGreeting() + ", " + username + "!");
        header.setFont(Theme.FONT_TITLE);
        header.setForeground(Theme.TEXT_DARK);

        JLabel subHeader = new JLabel("Here's your financial snapshot.");
        subHeader.setFont(Theme.FONT_PLAIN);
        subHeader.setForeground(Theme.TEXT_MUTED);

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        headerPanel.add(header);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(subHeader);

        // ── Summary cards ────────────────────────────────────────────────────────
        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, Theme.GAP, 0));
        cardsPanel.setOpaque(false);
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        totalSpentValue     = new JLabel("₹0.00");
        monthSpentValue     = new JLabel("₹0.00");
        activeBudgetsValue  = new JLabel("0");
        transactionCountValue = new JLabel("0");

        cardsPanel.add(makeCard("Total Spent",   totalSpentValue,      Theme.CARD_ACCENT_1));
        cardsPanel.add(makeCard("This Month",    monthSpentValue,      Theme.CARD_ACCENT_2));
        cardsPanel.add(makeCard("Active Budgets",activeBudgetsValue,   Theme.CARD_ACCENT_3));
        cardsPanel.add(makeCard("Transactions",  transactionCountValue, Theme.CARD_ACCENT_4));

        // ── Recent transactions table ─────────────────────────────────────────────
        String[] cols = {"ID", "Title", "Category", "Amount (₹)", "Date"};
        recentTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable recentTable = buildStyledTable(recentTableModel);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(100);

        JScrollPane tableScroll = new JScrollPane(recentTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        tableScroll.setPreferredSize(new Dimension(0, 180));

        JLabel recentLabel = sectionLabel("Recent Transactions");

        // ── Assemble ────────────────────────────────────────────────────────────
        JPanel centre = new JPanel();
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.setOpaque(false);

        centre.add(cardsPanel);
        centre.add(Box.createVerticalStrut(Theme.GAP));
        centre.add(recentLabel);
        centre.add(Box.createVerticalStrut(6));
        centre.add(tableScroll);

        add(headerPanel, BorderLayout.NORTH);
        add(centre,      BorderLayout.CENTER);
    }

    // ─── Data Refresh ─────────────────────────────────────────────────────────────

    /** Public method so MainFrame / ExpensePanel can trigger a refresh. */
    public void refreshData() {
        new SwingWorker<Void, Void>() {
            private double totalSpent;
            private double monthSpent;
            private int budgetCount;
            private int txCount;
            private List<Expense> recent;

            @Override
            protected Void doInBackground() {
                LocalDate now  = LocalDate.now();
                totalSpent     = service.getTotalSpent();
                monthSpent     = service.getMonthlyTotal(now.getMonthValue(), now.getYear());
                budgetCount    = service.getBudgetLimits().size();
                txCount        = service.getAllExpenses().size();
                recent         = service.getRecentExpenses(5);
                return null;
            }

            @Override
            protected void done() {
                totalSpentValue.setText(String.format("\u20b9%.2f", totalSpent));
                monthSpentValue.setText(String.format("\u20b9%.2f", monthSpent));
                activeBudgetsValue.setText(String.valueOf(budgetCount));
                transactionCountValue.setText(String.valueOf(txCount));

                // Update recent table
                recentTableModel.setRowCount(0);
                for (Expense e : recent) {
                    recentTableModel.addRow(new Object[]{
                        e.getId(),
                        e.getTitle(),
                        e.getCategory(),
                        String.format("\u20b9%.2f", e.getAmount()),
                        e.getDate().format(DATE_FMT)
                    });
                }

                repaint();
            }
        }.execute();
    }

    // ─── Helper: Card ─────────────────────────────────────────────────────────────

    private JPanel makeCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // White rounded card
                g2.setColor(Theme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS);
                // Left accent strip
                g2.setColor(accentColor);
                g2.fillRoundRect(0, 0, 6, getHeight(), 4, 4);
                // Right ghost arc for decoration
                g2.setColor(new Color(accentColor.getRed(), accentColor.getGreen(),
                                      accentColor.getBlue(), 20));
                g2.fillOval(getWidth() - 70, -20, 90, 90);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 16));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueLabel.setForeground(Theme.TEXT_DARK);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_SMALL);
        titleLabel.setForeground(Theme.TEXT_MUTED);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(valueLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(titleLabel);

        card.add(text, BorderLayout.CENTER);
        return card;
    }

    // ─── Helper: Styled Table ─────────────────────────────────────────────────────

    private JTable buildStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                c.setBackground(row % 2 == 0 ? Theme.TABLE_ROW_EVEN : Theme.TABLE_ROW_ODD);
                if (isRowSelected(row)) c.setBackground(Theme.TABLE_SELECT);
                c.setFont(Theme.FONT_PLAIN);
                return c;
            }
        };
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.getTableHeader().setFont(Theme.FONT_BOLD);
        table.getTableHeader().setBackground(Theme.TABLE_HEADER_BG);
        table.getTableHeader().setForeground(Theme.TABLE_HEADER_FG);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionBackground(Theme.TABLE_SELECT);
        table.setForeground(Theme.TEXT_DARK);
        return table;
    }

    // ─── Helper: Section Label ────────────────────────────────────────────────────

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_TITLE);
        l.setForeground(Theme.TEXT_DARK);
        return l;
    }

    // ─── Greeting ─────────────────────────────────────────────────────────────────

    private String getGreeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }
}
