package com.expensetracker.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

// The numbers shown on the dashboard for one month. Built once, never changed (no setters).
public class MonthlySummary {

    private final YearMonth month;
    private final BigDecimal totalIncome;
    private final BigDecimal totalExpense;
    private final BigDecimal balance;
    private final String highestSpendingCategory;     // null when there are no expenses
    private final int transactionCount;
    private final Map<String, BigDecimal> expenseByCategory;  // highest first

    public MonthlySummary(YearMonth month, BigDecimal totalIncome, BigDecimal totalExpense,
                          BigDecimal balance, String highestSpendingCategory, int transactionCount,
                          Map<String, BigDecimal> expenseByCategory) {
        this.month = month;
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.balance = balance;
        this.highestSpendingCategory = highestSpendingCategory;
        this.transactionCount = transactionCount;
        this.expenseByCategory = expenseByCategory;
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getHighestSpendingCategory() {
        return highestSpendingCategory;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public Map<String, BigDecimal> getExpenseByCategory() {
        return expenseByCategory;
    }
}
