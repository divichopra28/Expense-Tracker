package model;

import java.time.LocalDate;

/**
 * Represents a single expense entry in the tracker.
 * Contains all the fields needed to describe an expense.
 */
public class Expense {

    private int id;
    private String title;
    private double amount;
    private String category;
    private LocalDate date;

    /**
     * Full constructor to create an Expense object.
     *
     * @param id       Unique identifier for the expense
     * @param title    Short description of the expense
     * @param amount   Amount spent (must be positive)
     * @param category Category label (e.g., Food, Travel)
     * @param date     Date when the expense occurred
     */
    public Expense(int id, String title, double amount, String category, LocalDate date) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
    }

    // ─── Getters ─────────────────────────────────────────────────────────────────

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public double getAmount() {
        return amount;
    }

    public String getCategory() {
        return category;
    }

    public LocalDate getDate() {
        return date;
    }

    // ─── Setters ─────────────────────────────────────────────────────────────────

    public void setId(int id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    // ─── toString ────────────────────────────────────────────────────────────────

    /**
     * Human-readable representation of an Expense, formatted for console display.
     */
    @Override
    public String toString() {
        return String.format(
            "[ID: %d] %-30s | ₹%10.2f | %-15s | %s",
            id, title, amount, category, date.toString()
        );
    }
}
