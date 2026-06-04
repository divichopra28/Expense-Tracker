package ui;

import model.Expense;
import service.ExpenseService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.print.*;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * ExportPanel — export expenses to CSV using JFileChooser,
 * and print the monthly summary via Java's PrinterJob API.
 */
public class ExportPanel extends JPanel {

    private final ExpenseService    service;
    private final Supplier<List<Expense>> getFilteredResults;  // from SearchPanel

    // ─── Status label ─────────────────────────────────────────────────────────────
    private JLabel statusLabel;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public ExportPanel(ExpenseService service, Supplier<List<Expense>> getFilteredResults) {
        this.service            = service;
        this.getFilteredResults = getFilteredResults;
        setLayout(new BorderLayout(0, Theme.PAD));
        setBackground(Theme.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        buildUI();
    }

    // ─── UI Construction ──────────────────────────────────────────────────────────

    private void buildUI() {
        // Title
        JLabel title = new JLabel("Export & Print");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);

        // ── Export cards ─────────────────────────────────────────────────────────
        JPanel cardsPanel = new JPanel(new GridLayout(1, 3, Theme.GAP, 0));
        cardsPanel.setOpaque(false);

        cardsPanel.add(makeExportCard(
            "📄  All Expenses",
            "Export every expense record to a CSV file.",
            Theme.ACCENT,
            () -> {
                List<Expense> all = service.getAllExpenses();
                exportToCSV("all_expenses", all);
            }
        ));

        cardsPanel.add(makeExportCard(
            "📅  This Month",
            "Export only the current month's expenses.",
            Theme.SUCCESS,
            () -> {
                LocalDate now  = LocalDate.now();
                List<Expense> monthly = service.filterByMonth(
                    now.getMonthValue(), now.getYear());
                exportToCSV("expenses_" + now.getMonth().name().toLowerCase()
                            + "_" + now.getYear(), monthly);
            }
        ));

        cardsPanel.add(makeExportCard(
            "🔍  Filtered Results",
            "Export the results from the Search panel.",
            Theme.INFO,
            () -> {
                List<Expense> filtered = getFilteredResults.get();
                if (filtered.isEmpty()) {
                    showStatus("⚠ No filtered results to export. Use the Search panel first.", false);
                    return;
                }
                exportToCSV("filtered_expenses", filtered);
            }
        ));

        // ── Print card ───────────────────────────────────────────────────────────
        JPanel printCard = makeExportCard(
            "🖨  Print Monthly Summary",
            "Send the current month's summary to a printer or PDF.",
            Theme.WARNING,
            this::printMonthlySummary
        );

        // ── Status bar ───────────────────────────────────────────────────────────
        statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_PLAIN);
        statusLabel.setForeground(Theme.TEXT_MUTED);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        // ── Assemble ─────────────────────────────────────────────────────────────
        JPanel topPanel = new JPanel(new BorderLayout(0, Theme.GAP));
        topPanel.setOpaque(false);
        topPanel.add(title,      BorderLayout.NORTH);
        topPanel.add(cardsPanel, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(0, Theme.GAP));
        southPanel.setOpaque(false);
        southPanel.add(printCard,   BorderLayout.NORTH);
        southPanel.add(statusLabel, BorderLayout.SOUTH);

        add(topPanel,   BorderLayout.NORTH);
        add(southPanel, BorderLayout.SOUTH);
        add(new JPanel() {{ setOpaque(false); }}, BorderLayout.CENTER); // spacer
    }

    // ─── Export CSV ───────────────────────────────────────────────────────────────

    private void exportToCSV(String defaultName, List<Expense> expenses) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save CSV File");
        chooser.setSelectedFile(new File(defaultName + ".csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "CSV Files (*.csv)", "csv"));

        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        String path = file.getAbsolutePath();
        if (!path.toLowerCase().endsWith(".csv")) path += ".csv";
        final String finalPath = path;
        final int count = expenses.size();

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                service.exportToCSV(expenses, finalPath);
                return null;
            }
            @Override protected void done() {
                showStatus("✔ Exported " + count + " record(s) to: " + finalPath, true);
                JOptionPane.showMessageDialog(ExportPanel.this,
                    "Export successful!\n" + finalPath,
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        }.execute();
    }

    // ─── Print ────────────────────────────────────────────────────────────────────

    private void printMonthlySummary() {
        LocalDate now    = LocalDate.now();
        String summary   = service.getMonthlySummary(now.getMonthValue(), now.getYear());
        String printText = "Expense Tracker — Monthly Summary\n"
                         + "Generated: " + now + "\n\n"
                         + summary + "\n\n"
                         + "--- Budget Warnings ---\n"
                         + String.join("\n", service.checkBudgetWarnings());

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Expense Summary");
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g2.setFont(new Font("Monospaced", Font.PLAIN, 11));
            int y = 20;
            for (String line : printText.split("\n")) {
                g2.drawString(line, 0, y);
                y += 16;
                if (y > pageFormat.getImageableHeight()) break;
            }
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception {
                    job.print(); return null;
                }
                @Override protected void done() {
                    showStatus("✔ Print job sent successfully.", true);
                }
            }.execute();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────────

    private JPanel makeExportCard(String titleText, String desc, Color accent, Runnable action) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS);
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, 4, getHeight(), 3, 3);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel iconTitle = new JLabel(titleText);
        iconTitle.setFont(Theme.FONT_BOLD);
        iconTitle.setForeground(Theme.TEXT_DARK);

        JLabel descLabel = new JLabel("<html>" + desc + "</html>");
        descLabel.setFont(Theme.FONT_SMALL);
        descLabel.setForeground(Theme.TEXT_MUTED);

        RoundedButton btn = new RoundedButton("Export")
            .withBackground(accent)
            .withForeground(Color.WHITE);
        btn.addActionListener(e -> action.run());

        card.add(iconTitle, BorderLayout.NORTH);
        card.add(descLabel, BorderLayout.CENTER);
        card.add(btn,       BorderLayout.SOUTH);
        return card;
    }

    private void showStatus(String msg, boolean ok) {
        statusLabel.setText(msg);
        statusLabel.setForeground(ok ? Theme.SUCCESS : Theme.DANGER);
    }
}
