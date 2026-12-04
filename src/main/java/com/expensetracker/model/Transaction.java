package com.expensetracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// One Transaction object = one row of the transactions table.
public class Transaction {

    // Same list as the CHECK constraint in schema.sql
    public static final List<String> CATEGORIES = List.of(
            "Salary", "Food", "Travel", "Rent", "Shopping", "Education", "Entertainment", "Other");

    private int id;
    private TransactionType type;
    private BigDecimal amount;
    private String category;
    private String description;
    private LocalDate date;

    // Empty constructor: used later when the web page sends JSON to the backend
    public Transaction() {
    }

    // New transaction typed in by the user (id not known yet, the database creates it)
    public Transaction(TransactionType type, BigDecimal amount, String category,
                       String description, LocalDate date) {
        this.type = type;
        this.amount = amount;
        this.category = category;
        this.description = description;
        this.date = date;
    }

    // Transaction read back from the database (id is known)
    public Transaction(int id, TransactionType type, BigDecimal amount, String category,
                       String description, LocalDate date) {
        this(type, amount, category, description, date);
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    @Override
    public String toString() {
        return String.format("#%d %s %-7s %-13s %10s  %s",
                id, date, type, category, amount, description);
    }
}
