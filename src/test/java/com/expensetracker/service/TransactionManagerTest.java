package com.expensetracker.service;

import com.expensetracker.TestDatabase;
import com.expensetracker.dao.TransactionDao;
import com.expensetracker.model.MonthlySummary;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Integration tests: TransactionManager + TransactionDao against the real MySQL test database.
// Before every test the table is reset to the 10 rows from sample_data.sql (ids 1 to 10).
class TransactionManagerTest {

    private final TransactionDao dao = new TransactionDao();
    private final TransactionManager manager = new TransactionManager(dao);

    @BeforeEach
    void resetDatabase() throws Exception {
        TestDatabase.reset();
    }

    // BigDecimal: compare values with compareTo, because equals also compares scale (2.0 vs 2.00)
    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    // ---------- CRUD ----------

    @Test
    void addTransaction_savesRowAndAssignsId() throws SQLException {
        Transaction t = new Transaction(TransactionType.EXPENSE, new BigDecimal("99.50"), "Food",
                "Test lunch", LocalDate.of(2026, 12, 4));

        manager.addTransaction(t);

        assertTrue(t.getId() > 0, "the database should have generated an id");
        Transaction saved = manager.getTransaction(t.getId());
        assertAmount("99.50", saved.getAmount());
        assertEquals("Food", saved.getCategory());
        assertEquals("Test lunch", saved.getDescription());
        assertEquals(11, manager.getAllTransactions().size());
    }

    @Test
    void updateTransaction_changesStoredValues() throws SQLException {
        Transaction t = manager.getTransaction(3); // "Groceries", 850.50
        t.setAmount(new BigDecimal("900.00"));
        t.setDescription("Groceries (corrected)");

        assertTrue(manager.updateTransaction(t));

        Transaction updated = manager.getTransaction(3);
        assertAmount("900.00", updated.getAmount());
        assertEquals("Groceries (corrected)", updated.getDescription());
    }

    @Test
    void updateTransaction_unknownId_returnsFalse() throws SQLException {
        Transaction t = manager.getTransaction(3);
        t.setId(9999);
        assertFalse(manager.updateTransaction(t));
    }

    @Test
    void deleteTransaction_removesRow() throws SQLException {
        assertTrue(manager.deleteTransaction(3));

        assertNull(manager.getTransaction(3));
        assertEquals(9, manager.getAllTransactions().size());
        assertFalse(manager.deleteTransaction(3), "deleting twice should report nothing was deleted");
    }

    @Test
    void searchTransactions_filtersByCategoryTypeAndDate() throws SQLException {
        assertEquals(2, manager.searchTransactions(null, null, "Food", TransactionType.EXPENSE).size());
        assertEquals(1, manager.searchTransactions(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                null, TransactionType.INCOME).size());
        assertEquals(10, manager.searchTransactions(null, null, null, null).size());
    }

    // ---------- Monthly summary (expected values worked out by hand from sample_data.sql) ----------

    @Test
    void monthlySummary_calculatesTotalExpenses() throws SQLException {
        MonthlySummary nov = manager.getMonthlySummary(YearMonth.of(2026, 11));
        // 12000 + 850.50 + 1200 + 2499 + 399 + 3500
        assertAmount("20448.50", nov.getTotalExpense());
    }

    @Test
    void monthlySummary_calculatesTotalIncomeAndBalance() throws SQLException {
        MonthlySummary nov = manager.getMonthlySummary(YearMonth.of(2026, 11));
        assertAmount("45000.00", nov.getTotalIncome());
        assertAmount("24551.50", nov.getBalance());
    }

    @Test
    void monthlySummary_findsHighestSpendingCategory() throws SQLException {
        MonthlySummary nov = manager.getMonthlySummary(YearMonth.of(2026, 11));
        assertEquals("Rent", nov.getHighestSpendingCategory());
        assertEquals(7, nov.getTransactionCount());
        assertEquals(6, nov.getExpenseByCategory().size());
    }

    @Test
    void monthlySummary_emptyMonth_isAllZero() throws SQLException {
        MonthlySummary jan = manager.getMonthlySummary(YearMonth.of(2027, 1));
        assertAmount("0", jan.getTotalIncome());
        assertAmount("0", jan.getTotalExpense());
        assertAmount("0", jan.getBalance());
        assertNull(jan.getHighestSpendingCategory());
        assertEquals(0, jan.getTransactionCount());
    }

    // ---------- Invalid input and database errors ----------

    @Test
    void invalidAmount_isRejectedAndNothingIsSaved() throws SQLException {
        Transaction bad = new Transaction(TransactionType.EXPENSE, new BigDecimal("-10"), "Food",
                "bad", LocalDate.of(2026, 12, 4));

        assertThrows(IllegalArgumentException.class, () -> manager.addTransaction(bad));
        assertEquals(10, manager.getAllTransactions().size());
    }

    @Test
    void database_rejectsBadData_evenWhenJavaValidationIsSkipped() {
        // Calling the DAO directly skips TransactionManager.validate(), so only the CHECK constraint protects us
        Transaction bad = new Transaction(TransactionType.EXPENSE, new BigDecimal("10.00"), "Pizza",
                "bad", LocalDate.of(2026, 12, 4));

        assertThrows(SQLException.class, () -> dao.insert(bad));
    }
}
