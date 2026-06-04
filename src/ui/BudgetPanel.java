package ui;

import model.Expense;
import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * BudgetPanel — set category budgets and track spending progress.
 * Left: budget-set form.    Right: progress-bar list + warnings text area.
 */
public class BudgetPanel extends JPanel {

    private static final String[] CATEGORIES = {
        "Food", "Transport", "Housing", "Entertainment",
        "Health", "Education", "Shopping", "Other"
    };

    private final ExpenseService service;

    // ─── Left form ────────────────────────────────────────────────────────────────
    private JComboBox<String> catCombo;
    private JTextField        limitField;
    private JLabel            formError;

    // ─── Right panels ─────────────────────────────────────────────────────────────
    private JPanel  budgetListPanel;
    private JTextArea warningsArea;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public BudgetPanel(ExpenseService service) {
        this.service = service;
        setLayout(new BorderLayout(0, Theme.PAD));
        setBackground(Theme.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        buildUI();
        refreshBudgets();

        // Refresh on show
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) {
                refreshBudgets();
            }
        });
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        // ── Title ────────────────────────────────────────────────────────────────
        JLabel title = new JLabel("Budget Manager");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        add(title, BorderLayout.NORTH);

        // ── Left: set-budget form ────────────────────────────────────────────────
        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBackground(Theme.CARD_BG);
        leftPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(24, 24, 24, 24)));
        leftPanel.setPreferredSize(new Dimension(280, 0));

        JLabel formTitle = new JLabel("Set Budget");
        formTitle.setFont(Theme.FONT_BOLD);
        formTitle.setForeground(Theme.TEXT_DARK);
        formTitle.setAlignmentX(LEFT_ALIGNMENT);

        catCombo = new JComboBox<>(CATEGORIES);
        catCombo.setFont(Theme.FONT_PLAIN);
        catCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        catCombo.setAlignmentX(LEFT_ALIGNMENT);

        limitField = new JTextField();
        limitField.setFont(Theme.FONT_PLAIN);
        limitField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        limitField.setAlignmentX(LEFT_ALIGNMENT);
        limitField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        limitField.setToolTipText("Enter monthly budget limit (₹)");
        // Numeric-only
        limitField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyTyped(java.awt.event.KeyEvent e) {
                char c = e.getKeyChar();
                String text = limitField.getText();
                if (c == '.' && text.contains(".")) { e.consume(); return; }
                if (!Character.isDigit(c) && c != '.') e.consume();
            }
        });

        formError = new JLabel(" ");
        formError.setFont(Theme.FONT_SMALL);
        formError.setForeground(Theme.DANGER);
        formError.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton setBtn = new RoundedButton("Set Budget");
        setBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setBtn.setAlignmentX(CENTER_ALIGNMENT);
        setBtn.addActionListener(e -> handleSetBudget());

        leftPanel.add(formTitle);
        leftPanel.add(Box.createVerticalStrut(16));
        leftPanel.add(fLabel("Category"));
        leftPanel.add(Box.createVerticalStrut(4));
        leftPanel.add(catCombo);
        leftPanel.add(Box.createVerticalStrut(12));
        leftPanel.add(fLabel("Limit (₹)"));
        leftPanel.add(Box.createVerticalStrut(4));
        leftPanel.add(limitField);
        leftPanel.add(Box.createVerticalStrut(6));
        leftPanel.add(formError);
        leftPanel.add(Box.createVerticalStrut(8));
        leftPanel.add(setBtn);

        // ── Right: progress list + warnings ──────────────────────────────────────
        JPanel rightPanel = new JPanel(new BorderLayout(0, Theme.GAP));
        rightPanel.setOpaque(false);

        budgetListPanel = new JPanel();
        budgetListPanel.setLayout(new BoxLayout(budgetListPanel, BoxLayout.Y_AXIS));
        budgetListPanel.setBackground(Theme.CARD_BG);
        budgetListPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JScrollPane listScroll = new JScrollPane(budgetListPanel);
        listScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        listScroll.setPreferredSize(new Dimension(0, 300));

        JLabel listTitle = new JLabel("Active Budgets");
        listTitle.setFont(Theme.FONT_TITLE);
        listTitle.setForeground(Theme.TEXT_DARK);

        warningsArea = new JTextArea(5, 20);
        warningsArea.setFont(Theme.FONT_SMALL);
        warningsArea.setForeground(Theme.DANGER);
        warningsArea.setBackground(new Color(0xFFF3F3));
        warningsArea.setEditable(false);
        warningsArea.setLineWrap(true);
        warningsArea.setWrapStyleWord(true);
        warningsArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane warningScroll = new JScrollPane(warningsArea);
        warningScroll.setBorder(BorderFactory.createLineBorder(Theme.DANGER, 1, true));
        warningScroll.setPreferredSize(new Dimension(0, 110));

        JLabel warningTitle = new JLabel("⚠ Budget Warnings");
        warningTitle.setFont(Theme.FONT_BOLD);
        warningTitle.setForeground(Theme.DANGER);

        JPanel warningsPanel = new JPanel(new BorderLayout(0, 4));
        warningsPanel.setOpaque(false);
        warningsPanel.add(warningTitle, BorderLayout.NORTH);
        warningsPanel.add(warningScroll, BorderLayout.CENTER);

        JPanel listWrapper = new JPanel(new BorderLayout(0, 4));
        listWrapper.setOpaque(false);
        listWrapper.add(listTitle,    BorderLayout.NORTH);
        listWrapper.add(listScroll,   BorderLayout.CENTER);
        listWrapper.add(warningsPanel, BorderLayout.SOUTH);

        rightPanel.add(listWrapper, BorderLayout.CENTER);

        // ── Split ────────────────────────────────────────────────────────────────
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
        split.setDividerLocation(290);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);
        split.setContinuousLayout(true);

        add(split, BorderLayout.CENTER);
    }

    // ─── Handle Set Budget ────────────────────────────────────────────────────────

    private void handleSetBudget() {
        String cat   = (String) catCombo.getSelectedItem();
        String limSt = limitField.getText().trim();

        if (limSt.isEmpty()) {
            formError.setText("Please enter a limit amount.");
            return;
        }
        double limit;
        try {
            limit = Double.parseDouble(limSt);
            if (limit <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            formError.setText("Enter a valid positive amount.");
            return;
        }
        formError.setText(" ");

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                service.setBudget(cat, limit); return null;
            }
            @Override protected void done() {
                limitField.setText("");
                refreshBudgets();
                JOptionPane.showMessageDialog(BudgetPanel.this,
                    "Budget set for " + cat + ": ₹" + String.format("%.2f", limit),
                    "Budget Updated", JOptionPane.INFORMATION_MESSAGE);
            }
        }.execute();
    }

    // ─── Refresh Budget List ──────────────────────────────────────────────────────

    public void refreshBudgets() {
        new SwingWorker<Void, Void>() {
            private Map<String, Double> limits;
            private Map<String, Double> totals;
            private List<String>       warnings;

            @Override protected Void doInBackground() {
                limits   = service.getBudgetLimits();
                totals   = service.getTotalByCategory();
                warnings = service.checkBudgetWarnings();
                return null;
            }

            @Override protected void done() {
                budgetListPanel.removeAll();

                if (limits.isEmpty()) {
                    JLabel empty = new JLabel("No budgets set. Use the form to add one.");
                    empty.setFont(Theme.FONT_PLAIN);
                    empty.setForeground(Theme.TEXT_MUTED);
                    budgetListPanel.add(empty);
                } else {
                    for (Map.Entry<String, Double> entry : limits.entrySet()) {
                        String cat   = entry.getKey();
                        double lim   = entry.getValue();
                        double spent = totals.getOrDefault(cat, 0.0);
                        budgetListPanel.add(makeBudgetRow(cat, spent, lim));
                        budgetListPanel.add(Box.createVerticalStrut(10));
                    }
                }
                budgetListPanel.add(Box.createVerticalGlue());
                budgetListPanel.revalidate();
                budgetListPanel.repaint();

                // Warnings
                if (warnings.isEmpty()) {
                    warningsArea.setText("✔ All categories are within budget!");
                    warningsArea.setForeground(Theme.SUCCESS);
                } else {
                    warningsArea.setText(String.join("\n", warnings));
                    warningsArea.setForeground(Theme.DANGER);
                }
            }
        }.execute();
    }

    /** Builds one row: category name + progress bar + spent/limit text + remove button. */
    private JPanel makeBudgetRow(String cat, double spent, double lim) {
        JPanel row = new JPanel(new BorderLayout(8, 2));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        row.setAlignmentX(LEFT_ALIGNMENT);

        // Category label
        JLabel catLabel = new JLabel(cat);
        catLabel.setFont(Theme.FONT_BOLD);
        catLabel.setForeground(Theme.TEXT_DARK);
        catLabel.setPreferredSize(new Dimension(110, 20));

        // Progress bar
        int pct = lim > 0 ? (int) Math.min((spent / lim) * 100, 100) : 0;
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(pct);
        bar.setStringPainted(false);
        bar.setPreferredSize(new Dimension(0, 12));
        bar.setBorderPainted(false);
        if (pct >= 100)      bar.setForeground(Theme.DANGER);
        else if (pct >= 80)  bar.setForeground(Theme.WARNING);
        else                  bar.setForeground(Theme.SUCCESS);

        // Amount label
        JLabel amtLabel = new JLabel(String.format("₹%.0f / ₹%.0f  (%d%%)", spent, lim, pct));
        amtLabel.setFont(Theme.FONT_SMALL);
        amtLabel.setForeground(Theme.TEXT_MUTED);

        // Progress sub-panel
        JPanel progressSub = new JPanel();
        progressSub.setLayout(new BoxLayout(progressSub, BoxLayout.Y_AXIS));
        progressSub.setOpaque(false);
        bar.setAlignmentX(LEFT_ALIGNMENT);
        amtLabel.setAlignmentX(LEFT_ALIGNMENT);
        progressSub.add(bar);
        progressSub.add(Box.createVerticalStrut(2));
        progressSub.add(amtLabel);

        // Remove button
        JButton removeBtn = new JButton("✕");
        removeBtn.setFont(Theme.FONT_SMALL);
        removeBtn.setForeground(Theme.DANGER);
        removeBtn.setContentAreaFilled(false);
        removeBtn.setBorderPainted(false);
        removeBtn.setFocusPainted(false);
        removeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        removeBtn.setToolTipText("Remove budget for " + cat);
        removeBtn.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(this,
                "Remove budget for \"" + cat + "\"?", "Confirm",
                JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                service.removeBudget(cat);
                refreshBudgets();
            }
        });

        row.add(catLabel,    BorderLayout.WEST);
        row.add(progressSub, BorderLayout.CENTER);
        row.add(removeBtn,   BorderLayout.EAST);
        return row;
    }

    private JLabel fLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_BOLD);
        l.setForeground(Theme.TEXT_DARK);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }
}
