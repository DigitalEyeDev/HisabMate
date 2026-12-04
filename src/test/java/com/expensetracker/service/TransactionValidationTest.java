package com.expensetracker.service;

import com.expensetracker.dao.TransactionDao;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit tests: only the validation rules, no database needed.
class TransactionValidationTest {

    private final TransactionManager manager = new TransactionManager(new TransactionDao());

    private Transaction validTransaction() {
        return new Transaction(TransactionType.EXPENSE, new BigDecimal("100.00"), "Food",
                "Lunch", LocalDate.of(2026, 12, 4));
    }

    @Test
    void validTransaction_passes() {
        assertDoesNotThrow(() -> manager.validate(validTransaction()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1", "-250.50"})
    void zeroOrNegativeAmount_isRejected(String amount) {
        Transaction t = validTransaction();
        t.setAmount(new BigDecimal(amount));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> manager.validate(t));
        assertEquals("Amount must be greater than zero", e.getMessage());
    }

    @Test
    void missingAmount_isRejected() {
        Transaction t = validTransaction();
        t.setAmount(null);
        assertThrows(IllegalArgumentException.class, () -> manager.validate(t));
    }

    @Test
    void amountWithMoreThanTwoDecimals_isRejected() {
        Transaction t = validTransaction();
        t.setAmount(new BigDecimal("10.999"));
        assertThrows(IllegalArgumentException.class, () -> manager.validate(t));
    }

    @Test
    void unknownCategory_isRejected() {
        Transaction t = validTransaction();
        t.setCategory("Pizza");
        assertThrows(IllegalArgumentException.class, () -> manager.validate(t));
    }

    @Test
    void missingTypeOrDate_isRejected() {
        Transaction noType = validTransaction();
        noType.setType(null);
        assertThrows(IllegalArgumentException.class, () -> manager.validate(noType));

        Transaction noDate = validTransaction();
        noDate.setDate(null);
        assertThrows(IllegalArgumentException.class, () -> manager.validate(noDate));
    }
}
