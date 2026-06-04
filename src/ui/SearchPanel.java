package ui;

import model.Expense;
import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * SearchPanel — multi-field search and filter with results table.
 * Fields: keyword, category, date-from, date-to, min amount, max amount.
 */
public class SearchPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final ExpenseService service;

    // ─── Fields ───────────────────────────────────────────────────────────────────
    private JTextField     keywordField;
    private JComboBox<String> catCombo;
    private JTextField     dateFromField;
    private JTextField     dateToField;
    private JTextField     minAmtField;
    private JTextField     maxAmtField;

    // ─── Table ────────────────────────────────────────────────────────────────────
    private DefaultTableModel tableModel;

    // ─── Footer ───────────────────────────────────────────────────────────────────
    private JLabel resultCountLabel;
    private JLabel resultTotalLabel;

    // ─── Last results (exposed for ExportPanel) ───────────────────────────────────
    private List<Expense> lastResults = List.of();

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public SearchPanel(ExpenseService service) {
        this.service = service;
        setLayout(new BorderLayout(0, Theme.GAP));
        setBackground(Theme.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        buildUI();
    }

    public List<Expense> getLastResults() {
        return lastResults;
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        // ── Title ────────────────────────────────────────────────────────────────
        JLabel title = new JLabel("Search & Filter");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);

        // ── Search form ──────────────────────────────────────────────────────────
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBackground(Theme.CARD_BG);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(16, 20, 16, 20)));

        GridBagConstraints lc = new GridBagConstraints();
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(6, 4, 6, 8);

        GridBagConstraints fc = new GridBagConstraints();
        fc.fill   = GridBagConstraints.HORIZONTAL;
        fc.weightx = 1.0;
        fc.insets = new Insets(6, 0, 6, 16);

        // Row 0: keyword  |  category
        keywordField = makeTextField("Search title…");
        String[] cats = {"All","Food","Transport","Housing","Entertainment",
                          "Health","Education","Shopping","Other"};
        catCombo = new JComboBox<>(cats);
        catCombo.setFont(Theme.FONT_PLAIN);

        addFormRow(formPanel, "Keyword:",  keywordField, lc, fc, 0, 0);
        addFormRow(formPanel, "Category:", catCombo,     lc, fc, 2, 0);

        // Row 1: date from | date to
        dateFromField = makeTextField("From: dd-MM-yyyy");
        dateToField   = makeTextField("To:   dd-MM-yyyy");
        addFormRow(formPanel, "Date From:", dateFromField, lc, fc, 0, 1);
        addFormRow(formPanel, "Date To:",   dateToField,   lc, fc, 2, 1);

        // Row 2: min amount | max amount
        minAmtField = makeTextField("Min ₹");
        maxAmtField = makeTextField("Max ₹");
        addNumericFilter(minAmtField);
        addNumericFilter(maxAmtField);
        addFormRow(formPanel, "Min Amount:", minAmtField, lc, fc, 0, 2);
        addFormRow(formPanel, "Max Amount:", maxAmtField, lc, fc, 2, 2);

        // Buttons row
        RoundedButton searchBtn = new RoundedButton("Search");
        RoundedButton resetBtn  = new RoundedButton("Reset",
            Theme.BORDER, Theme.TEXT_DARK, Theme.RADIUS);
        searchBtn.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> resetForm());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.add(searchBtn);
        btnRow.add(resetBtn);

        GridBagConstraints btnC = new GridBagConstraints();
        btnC.gridx = 0; btnC.gridy = 3;
        btnC.gridwidth = 4;
        btnC.anchor = GridBagConstraints.WEST;
        btnC.insets = new Insets(8, 4, 4, 4);
        formPanel.add(btnRow, btnC);

        // ── Results table ────────────────────────────────────────────────────────
        String[] cols = {"ID", "Title", "Category", "Amount (₹)", "Date"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable table = new JTable(tableModel) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                c.setBackground(row % 2 == 0 ? Theme.TABLE_ROW_EVEN : Theme.TABLE_ROW_ODD);
                if (isRowSelected(row)) c.setBackground(Theme.TABLE_SELECT);
                c.setFont(Theme.FONT_PLAIN);
                c.setForeground(Theme.TEXT_DARK);
                return c;
            }
        };
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_BOLD);
        header.setBackground(Theme.TABLE_HEADER_BG);
        header.setForeground(Theme.TABLE_HEADER_FG);
        header.setReorderingAllowed(false);

        int[] widths = {50, 220, 120, 110, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));

        // ── Footer ───────────────────────────────────────────────────────────────
        resultCountLabel = new JLabel("Showing 0 results");
        resultCountLabel.setFont(Theme.FONT_PLAIN);
        resultCountLabel.setForeground(Theme.TEXT_MUTED);

        resultTotalLabel = new JLabel("Total: ₹0.00");
        resultTotalLabel.setFont(Theme.FONT_BOLD);
        resultTotalLabel.setForeground(Theme.ACCENT);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(resultCountLabel,  BorderLayout.WEST);
        footer.add(resultTotalLabel,  BorderLayout.EAST);

        // ── Assemble ─────────────────────────────────────────────────────────────
        JPanel northPanel = new JPanel(new BorderLayout(0, Theme.GAP));
        northPanel.setOpaque(false);
        northPanel.add(title,     BorderLayout.NORTH);
        northPanel.add(formPanel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);
        add(scroll,     BorderLayout.CENTER);
        add(footer,     BorderLayout.SOUTH);
    }

    // ─── Search ───────────────────────────────────────────────────────────────────

    private void performSearch() {
        String keyword = keywordField.getText().trim();
        String cat     = catCombo.getSelectedIndex() == 0 ? "" :
                         (String) catCombo.getSelectedItem();
        LocalDate from = parseDate(dateFromField.getText().trim());
        LocalDate to   = parseDate(dateToField.getText().trim());

        double minAmt = 0, maxAmt = 0;
        try { minAmt = Double.parseDouble(minAmtField.getText().trim()); } catch (Exception e2) {}
        try { maxAmt = Double.parseDouble(maxAmtField.getText().trim()); } catch (Exception e2) {}

        final double fMin = minAmt, fMax = maxAmt;

        new SwingWorker<List<Expense>, Void>() {
            @Override protected List<Expense> doInBackground() {
                return service.advancedSearch(keyword, cat, from, to, fMin, fMax);
            }
            @Override protected void done() {
                try {
                    lastResults = get();
                    tableModel.setRowCount(0);
                    double total = 0;
                    for (Expense e : lastResults) {
                        tableModel.addRow(new Object[]{
                            e.getId(), e.getTitle(), e.getCategory(),
                            String.format("₹%.2f", e.getAmount()),
                            e.getDate().format(DATE_FMT)
                        });
                        total += e.getAmount();
                    }
                    resultCountLabel.setText("Showing " + lastResults.size() + " result(s)");
                    resultTotalLabel.setText("Total: ₹" + String.format("%,.2f", total));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    private void resetForm() {
        keywordField.setText("");
        catCombo.setSelectedIndex(0);
        dateFromField.setText("");
        dateToField.setText("");
        minAmtField.setText("");
        maxAmtField.setText("");
        tableModel.setRowCount(0);
        resultCountLabel.setText("Showing 0 results");
        resultTotalLabel.setText("Total: ₹0.00");
        lastResults = List.of();
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────────

    private void addFormRow(JPanel panel, String label, Component field,
                             GridBagConstraints lc, GridBagConstraints fc,
                             int col, int row) {
        lc.gridx = col;    lc.gridy = row;
        fc.gridx = col+1;  fc.gridy = row;

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BOLD);
        lbl.setForeground(Theme.TEXT_DARK);
        panel.add(lbl, lc);
        panel.add(field, fc);
    }

    private JTextField makeTextField(String tooltip) {
        JTextField tf = new JTextField();
        tf.setFont(Theme.FONT_PLAIN);
        tf.setToolTipText(tooltip);
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return tf;
    }

    private void addNumericFilter(JTextField tf) {
        tf.addKeyListener(new java.awt.event.KeyAdapter() {
            boolean hasDot = false;
            @Override public void keyTyped(java.awt.event.KeyEvent e) {
                char c = e.getKeyChar();
                if (c == '.' && !hasDot) { hasDot = true; return; }
                if (!Character.isDigit(c)) e.consume();
            }
        });
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s, DATE_FMT); } catch (DateTimeParseException e) { return null; }
    }
}
