package com.expensetracker.ui;

import com.expensetracker.dao.TransactionDao;
import com.expensetracker.service.TransactionManager;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

// Checks what the browser receives when something goes wrong. No database or web server needed.
class TransactionControllerTest {

    private final TransactionController controller =
            new TransactionController(new TransactionManager(new TransactionDao()));

    @Test
    void badInput_returns400WithTheValidationMessage() {
        ResponseEntity<Map<String, String>> response =
                controller.handleBadInput(new IllegalArgumentException("Amount must be greater than zero"));

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Amount must be greater than zero", response.getBody().get("error"));
    }

    @Test
    void databaseError_returns500WithoutInternalDetails() {
        // (This test prints a stack trace on purpose: the controller logs the real error for the developer.)
        ResponseEntity<Map<String, String>> response =
                controller.handleDatabaseError(new SQLException("Access denied for user 'root'@'localhost'"));

        assertEquals(500, response.getStatusCode().value());
        assertFalse(response.getBody().get("error").contains("root"),
                "database details must not be sent to the browser");
    }
}
