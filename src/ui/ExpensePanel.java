package ui;

import model.Expense;
import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * ExpensePanel — main CRUD screen.
 * Toolbar: keyword search, category filter, month filter, sort selector, Add button.
 * Table: styled rows with per-row Edit / Delete action buttons.
 */
public class ExpensePanel extends JPanel {

    // ─── Categories ───────────────────────────────────────────────────────────────
    public static final String[] CATEGORIES = {
        "All", "Food", "Transport", "Housing", "Entertainment",
        "Health", "Education", "Shopping", "Other"
    };
    private static final String[] FORM_CATEGORIES = {
        "Food", "Transport", "Housing", "Entertainment",
        "Health", "Education", "Shopping", "Other"
    };
    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final ExpenseService service;
    private final Runnable       onDataChanged;   // notifies DashboardPanel

    // ─── Table ────────────────────────────────────────────────────────────────────
    private DefaultTableModel tableModel;
    private JTable            table;
    private List<Expense>     currentList;

    // ─── Toolbar ──────────────────────────────────────────────────────────────────
    private JTextField  searchField;
    private JComboBox<String> catFilter;
    private JComboBox<String> monthFilter;
    private JComboBox<String> sortCombo;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public ExpensePanel(ExpenseService service, Runnable onDataChanged) {
        this.service       = service;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, Theme.GAP));
        setBackground(Theme.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));

        buildToolbar();
        buildTable();
        refreshTable();
    }

    // ─── Toolbar ─────────────────────────────────────────────────────────────────

    private void buildToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        searchField = new JTextField(14);
        searchField.setFont(Theme.FONT_PLAIN);
        searchField.setToolTipText("Search by title…");
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        // Live search
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { refreshTable(); }
            public void removeUpdate(DocumentEvent e)  { refreshTable(); }
            public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });

        catFilter = new JComboBox<>(CATEGORIES);
        catFilter.setFont(Theme.FONT_PLAIN);
        catFilter.addActionListener(e -> refreshTable());

        String[] months = {"All Months","Jan","Feb","Mar","Apr","May","Jun",
                            "Jul","Aug","Sep","Oct","Nov","Dec"};
        monthFilter = new JComboBox<>(months);
        monthFilter.setFont(Theme.FONT_PLAIN);
        monthFilter.addActionListener(e -> refreshTable());

        sortCombo = new JComboBox<>(new String[]{
            "Date ↓ (newest)", "Date ↑ (oldest)", "Amount ↓", "Amount ↑"});
        sortCombo.setFont(Theme.FONT_PLAIN);
        sortCombo.addActionListener(e -> refreshTable());

        RoundedButton addBtn = new RoundedButton("+ Add Expense")
            .withBackground(Theme.SUCCESS)
            .withForeground(Color.WHITE);
        addBtn.addActionListener(e -> showExpenseDialog(null));

        toolbar.add(new JLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(new JLabel("Category:"));
        toolbar.add(catFilter);
        toolbar.add(new JLabel("Month:"));
        toolbar.add(monthFilter);
        toolbar.add(new JLabel("Sort:"));
        toolbar.add(sortCombo);
        toolbar.add(Box.createHorizontalStrut(8));
        toolbar.add(addBtn);

        add(toolbar, BorderLayout.NORTH);
    }

    // ─── Table ────────────────────────────────────────────────────────────────────

    private void buildTable() {
        String[] cols = {"ID", "Title", "Category", "Amount (₹)", "Date", "Actions"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 5; }
            @Override public Class<?> getColumnClass(int c) {
                return c == 5 ? JPanel.class : Object.class;
            }
        };

        table = new JTable(tableModel) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (col != 5) {
                    c.setBackground(row % 2 == 0 ? Theme.TABLE_ROW_EVEN : Theme.TABLE_ROW_ODD);
                    if (isRowSelected(row)) c.setBackground(Theme.TABLE_SELECT);
                    c.setFont(Theme.FONT_PLAIN);
                    c.setForeground(Theme.TEXT_DARK);
                }
                return c;
            }
        };

        table.setRowHeight(38);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.TABLE_SELECT);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_BOLD);
        header.setBackground(Theme.TABLE_HEADER_BG);
        header.setForeground(Theme.TABLE_HEADER_FG);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);

        // Column widths
        int[] widths = {50, 220, 120, 110, 110, 120};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Actions column renderer + editor
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionCellRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ActionCellEditor());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        scroll.getViewport().setBackground(Theme.CARD_BG);

        add(scroll, BorderLayout.CENTER);
    }

    // ─── Table Refresh ────────────────────────────────────────────────────────────

    public void refreshTable() {
        String keyword = searchField == null ? "" : searchField.getText().trim();
        String cat     = catFilter   == null ? "All" : (String) catFilter.getSelectedItem();
        int   month    = monthFilter == null ? 0 : monthFilter.getSelectedIndex(); // 0=All, 1=Jan…
        int   sort     = sortCombo   == null ? 0 : sortCombo.getSelectedIndex();

        List<Expense> all = service.getAllExpenses();

        // Filter keyword
        if (!keyword.isBlank()) {
            String lk = keyword.toLowerCase();
            all = all.stream()
                .filter(e -> e.getTitle().toLowerCase().contains(lk))
                .collect(java.util.stream.Collectors.toList());
        }
        // Filter category
        if (cat != null && !cat.equals("All")) {
            String fc = cat;
            all = all.stream()
                .filter(e -> e.getCategory().equalsIgnoreCase(fc))
                .collect(java.util.stream.Collectors.toList());
        }
        // Filter month
        if (month > 0) {
            int m = month;
            int y = LocalDate.now().getYear();
            all = all.stream()
                .filter(e -> e.getDate().getMonthValue() == m && e.getDate().getYear() == y)
                .collect(java.util.stream.Collectors.toList());
        }
        // Sort
        switch (sort) {
            case 0 -> all.sort(java.util.Comparator.comparing(Expense::getDate).reversed());
            case 1 -> all.sort(java.util.Comparator.comparing(Expense::getDate));
            case 2 -> all.sort(java.util.Comparator.comparingDouble(Expense::getAmount).reversed());
            case 3 -> all.sort(java.util.Comparator.comparingDouble(Expense::getAmount));
        }

        currentList = all;
        tableModel.setRowCount(0);
        for (Expense e : all) {
            tableModel.addRow(new Object[]{
                e.getId(), e.getTitle(), e.getCategory(),
                String.format("\u20b9%.2f", e.getAmount()),
                e.getDate().format(DATE_FMT), "actions"
            });
        }
    }

    // ─── Add / Edit Dialog ────────────────────────────────────────────────────────

    private void showExpenseDialog(Expense existing) {
        boolean isEdit = (existing != null);
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
            isEdit ? "Edit Expense" : "Add Expense", true);
        dialog.setSize(420, 430);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        root.setBackground(Color.WHITE);

        // Fields
        JTextField titleField  = styledTextField(isEdit ? existing.getTitle() : "");
        JTextField amountField = styledTextField(isEdit ? String.format("%.2f", existing.getAmount()) : "");
        JComboBox<String> catBox = new JComboBox<>(FORM_CATEGORIES);
        catBox.setFont(Theme.FONT_PLAIN);
        if (isEdit) catBox.setSelectedItem(existing.getCategory());
        JTextField dateField = styledTextField(
            isEdit ? existing.getDate().format(DATE_FMT) : LocalDate.now().format(DATE_FMT));
        dateField.setToolTipText("Format: dd-MM-yyyy");

        // Numeric-only key adapter for amount
        amountField.addKeyListener(new KeyAdapter() {
            @Override public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                String text = amountField.getText();
                if (c == '.' && text.contains(".")) { e.consume(); return; }
                if (!Character.isDigit(c) && c != '.') e.consume();
            }
        });

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton saveBtn = new RoundedButton(isEdit ? "Update" : "Save");
        saveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        saveBtn.setAlignmentX(CENTER_ALIGNMENT);
        saveBtn.addActionListener(ev -> {
            String title    = titleField.getText().trim();
            String amountSt = amountField.getText().trim();
            String category = (String) catBox.getSelectedItem();
            String dateSt   = dateField.getText().trim();

            if (title.isEmpty()) { errorLabel.setText("Title cannot be empty."); return; }
            double amount;
            try { amount = Double.parseDouble(amountSt); if (amount <= 0) throw new NumberFormatException(); }
            catch (NumberFormatException ex) { errorLabel.setText("Enter a valid positive amount."); return; }
            LocalDate date;
            try { date = LocalDate.parse(dateSt, DATE_FMT); }
            catch (DateTimeParseException ex) { errorLabel.setText("Date must be dd-MM-yyyy."); return; }

            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    if (isEdit) {
                        service.editExpense(existing.getId(), title, amount, category, date);
                    } else {
                        service.addExpense(new Expense(0, title, amount, category, date));
                    }
                    return null;
                }
                @Override protected void done() {
                    refreshTable();
                    onDataChanged.run();
                    dialog.dispose();
                }
            }.execute();
        });

        RoundedButton cancelBtn = new RoundedButton("Cancel",
            Theme.BORDER, Theme.TEXT_DARK, Theme.RADIUS);
        cancelBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        cancelBtn.setAlignmentX(CENTER_ALIGNMENT);
        cancelBtn.addActionListener(ev -> dialog.dispose());

        root.add(dialogTitle(isEdit ? "Edit Expense" : "New Expense"));
        root.add(Box.createVerticalStrut(16));
        root.add(fieldLabel("Title"));
        root.add(Box.createVerticalStrut(4));    root.add(titleField);
        root.add(Box.createVerticalStrut(10));
        root.add(fieldLabel("Amount (₹)"));
        root.add(Box.createVerticalStrut(4));    root.add(amountField);
        root.add(Box.createVerticalStrut(10));
        root.add(fieldLabel("Category"));
        root.add(Box.createVerticalStrut(4));    root.add(catBox);
        root.add(Box.createVerticalStrut(10));
        root.add(fieldLabel("Date (dd-MM-yyyy)"));
        root.add(Box.createVerticalStrut(4));    root.add(dateField);
        root.add(Box.createVerticalStrut(8));
        root.add(errorLabel);
        root.add(Box.createVerticalStrut(8));
        root.add(saveBtn);
        root.add(Box.createVerticalStrut(6));
        root.add(cancelBtn);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    // ─── Delete ───────────────────────────────────────────────────────────────────

    private void deleteExpense(int id, String title) {
        int choice = JOptionPane.showConfirmDialog(this,
            "Delete expense \"" + title + "\"?", "Confirm Delete",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                service.deleteExpense(id); return null;
            }
            @Override protected void done() {
                refreshTable(); onDataChanged.run();
            }
        }.execute();
    }

    // ─── Action Column: Renderer ──────────────────────────────────────────────────

    private class ActionCellRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v,
                boolean sel, boolean foc, int row, int col) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
            p.setBackground(row % 2 == 0 ? Theme.TABLE_ROW_EVEN : Theme.TABLE_ROW_ODD);
            p.add(smallIconBtn("✏", Theme.ACCENT));
            p.add(smallIconBtn("🗑", Theme.DANGER));
            return p;
        }
    }

    // ─── Action Column: Editor ────────────────────────────────────────────────────
    // Note: fireEditingStopped() is declared on AbstractCellEditor and must be
    // called from within this inner class, not from a lambda in the outer class.

    private class ActionCellEditor extends AbstractCellEditor implements TableCellEditor {

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v,
                boolean sel, int row, int col) {

            JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
            p.setBackground(Theme.TABLE_ROW_EVEN);

            JButton editBtn = smallIconBtn("✏", Theme.ACCENT);
            JButton delBtn  = smallIconBtn("🗑", Theme.DANGER);

            editBtn.addActionListener(e -> {
                int editingRow = table.getEditingRow();
                fireEditingStopped();          // must be called on this editor instance
                if (editingRow >= 0 && editingRow < currentList.size()) {
                    showExpenseDialog(currentList.get(editingRow));
                }
            });

            delBtn.addActionListener(e -> {
                int editingRow = table.getEditingRow();
                fireEditingStopped();          // must be called on this editor instance
                if (editingRow >= 0 && editingRow < currentList.size()) {
                    Expense ex = currentList.get(editingRow);
                    deleteExpense(ex.getId(), ex.getTitle());
                }
            });

            p.add(editBtn);
            p.add(delBtn);
            return p;
        }

        @Override
        public Object getCellEditorValue() { return ""; }
    }

    private JButton smallIconBtn(String icon, Color color) {
        JButton btn = new JButton(icon);
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        btn.setForeground(color);
        btn.setBackground(color.brighter().brighter());
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(34, 28));
        return btn;
    }

    // ─── Dialog helpers ───────────────────────────────────────────────────────────

    private JLabel dialogTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_TITLE);
        l.setForeground(Theme.TEXT_DARK);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_BOLD);
        l.setForeground(Theme.TEXT_DARK);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JTextField styledTextField(String value) {
        JTextField tf = new JTextField(value);
        tf.setFont(Theme.FONT_PLAIN);
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return tf;
    }
}
