package com.expensetracker.ui;

import com.expensetracker.model.MonthlySummary;
import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import com.expensetracker.service.TransactionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

// Receives HTTP requests from the web page and returns JSON.
// It only translates between HTTP and Java; the real work happens in TransactionManager.
@RestController
@RequestMapping("/api")
public class TransactionController {

    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);

    private final TransactionManager manager;

    public TransactionController(TransactionManager manager) {
        this.manager = manager;
    }

    // GET /api/transactions?from=2026-11-01&to=2026-11-30&category=Food&type=EXPENSE  (all optional)
    @GetMapping("/transactions")
    public List<Transaction> getTransactions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) TransactionType type) throws SQLException {
        return manager.searchTransactions(from, to, category, type);
    }

    // POST /api/transactions  with the new transaction as JSON in the body
    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public Transaction addTransaction(@RequestBody Transaction t) throws SQLException {
        return manager.addTransaction(t);
    }

    // PUT /api/transactions/5  with the edited transaction as JSON in the body
    @PutMapping("/transactions/{id}")
    public ResponseEntity<Void> updateTransaction(@PathVariable int id, @RequestBody Transaction t)
            throws SQLException {
        t.setId(id);
        boolean updated = manager.updateTransaction(t);
        return updated ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // DELETE /api/transactions/5
    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable int id) throws SQLException {
        boolean deleted = manager.deleteTransaction(id);
        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // GET /api/summary?month=2026-11
    @GetMapping("/summary")
    public MonthlySummary getSummary(@RequestParam String month) throws SQLException {
        return manager.getMonthlySummary(YearMonth.parse(month));
    }

    // GET /api/categories  -> the page fills its dropdowns from this list
    @GetMapping("/categories")
    public List<String> getCategories() {
        return Transaction.CATEGORIES;
    }

    // Bad input from the user -> 400 Bad Request with a readable message
    @ExceptionHandler({IllegalArgumentException.class, DateTimeParseException.class})
    public ResponseEntity<Map<String, String>> handleBadInput(RuntimeException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    // Database problem -> 500, details go to the server log, not to the browser
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<Map<String, String>> handleDatabaseError(SQLException e) {
        log.error("Database error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Database error. Please try again later."));
    }
}
