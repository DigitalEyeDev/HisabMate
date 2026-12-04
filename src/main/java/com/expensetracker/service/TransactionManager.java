package com.expensetracker.service;

import com.expensetracker.dao.TransactionDao;
import com.expensetracker.model.MonthlySummary;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

// Business logic: checks the data is valid, then asks the DAO to save or load it.
// @Service lets Spring create one TransactionManager and hand it to the controller.
@Service
public class TransactionManager {

    private final TransactionDao dao;

    // Spring passes in the TransactionDao (constructor injection)
    public TransactionManager(TransactionDao dao) {
        this.dao = dao;
    }

    public Transaction addTransaction(Transaction t) throws SQLException {
        validate(t);
        int newId = dao.insert(t);
        t.setId(newId);
        return t;
    }

    public List<Transaction> getAllTransactions() throws SQLException {
        return dao.findAll();
    }

    public Transaction getTransaction(int id) throws SQLException {
        return dao.findById(id);
    }

    public List<Transaction> searchTransactions(LocalDate from, LocalDate to, String category,
                                                TransactionType type) throws SQLException {
        return dao.find(from, to, category, type);
    }

    // Returns false if no transaction has this id
    public boolean updateTransaction(Transaction t) throws SQLException {
        validate(t);
        return dao.update(t);
    }

    // Returns false if no transaction has this id
    public boolean deleteTransaction(int id) throws SQLException {
        return dao.delete(id);
    }

    // Totals come from SQL (SUM, COUNT, GROUP BY); balance and top category are worked out here in Java
    public MonthlySummary getMonthlySummary(YearMonth month) throws SQLException {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        BigDecimal income = dao.sumByType(TransactionType.INCOME, from, to);
        BigDecimal expense = dao.sumByType(TransactionType.EXPENSE, from, to);
        BigDecimal balance = income.subtract(expense);
        int count = dao.countBetween(from, to);
        Map<String, BigDecimal> byCategory = dao.expenseTotalsByCategory(from, to);

        // The map is sorted highest first, so the first key is the top category
        String topCategory = byCategory.isEmpty() ? null : byCategory.keySet().iterator().next();

        return new MonthlySummary(month, income, expense, balance, topCategory, count, byCategory);
    }

    // Throws IllegalArgumentException with a message the user can understand
    public void validate(Transaction t) {
        if (t == null) {
            throw new IllegalArgumentException("Transaction details are missing");
        }
        if (t.getType() == null) {
            throw new IllegalArgumentException("Type is required (INCOME or EXPENSE)");
        }
        if (t.getAmount() == null || t.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (t.getAmount().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places");
        }
        if (t.getCategory() == null || !Transaction.CATEGORIES.contains(t.getCategory())) {
            throw new IllegalArgumentException("Category must be one of " + Transaction.CATEGORIES);
        }
        if (t.getDate() == null) {
            throw new IllegalArgumentException("Date is required");
        }
        if (t.getDescription() != null && t.getDescription().length() > 255) {
            throw new IllegalArgumentException("Description can be at most 255 characters");
        }
    }
}
