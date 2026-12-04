package com.expensetracker.dao;

import com.expensetracker.model.Transaction;
import com.expensetracker.model.TransactionType;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// All SQL for the transactions table lives here (DAO = Data Access Object).
// @Repository lets Spring create one TransactionDao and pass it to TransactionManager.
@Repository
public class TransactionDao {

    // INSERT a new row and return the id MySQL generated for it
    public int insert(Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions (type, amount, category, description, transaction_date) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setFields(stmt, t);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // SELECT one row by primary key; returns null if no such id
    public Transaction findById(int id) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Transaction> findAll() throws SQLException {
        return find(null, null, null, null);
    }

    // SELECT with optional filters. Any filter that is null is simply left out of the WHERE clause.
    public List<Transaction> find(LocalDate from, LocalDate to, String category, TransactionType type)
            throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM transactions WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (from != null) {
            sql.append(" AND transaction_date >= ?");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND transaction_date <= ?");
            params.add(Date.valueOf(to));
        }
        if (category != null) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        if (type != null) {
            sql.append(" AND type = ?");
            params.add(type.name());
        }
        sql.append(" ORDER BY transaction_date DESC, id DESC");

        List<Transaction> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        }
        return result;
    }

    // UPDATE an existing row; returns false if the id does not exist
    public boolean update(Transaction t) throws SQLException {
        String sql = "UPDATE transactions SET type = ?, amount = ?, category = ?, description = ?, "
                + "transaction_date = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            setFields(stmt, t);
            stmt.setInt(6, t.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    // DELETE a row; returns false if the id does not exist
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    // SUM of all INCOME or all EXPENSE amounts between two dates (inclusive)
    public BigDecimal sumByType(TransactionType type, LocalDate from, LocalDate to) throws SQLException {
        // SUM over zero rows gives NULL, so COALESCE turns that into 0
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM transactions "
                + "WHERE type = ? AND transaction_date BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, type.name());
            stmt.setDate(2, Date.valueOf(from));
            stmt.setDate(3, Date.valueOf(to));
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    // COUNT of all transactions between two dates
    public int countBetween(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT COUNT(*) FROM transactions WHERE transaction_date BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDate(1, Date.valueOf(from));
            stmt.setDate(2, Date.valueOf(to));
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // Total EXPENSE per category, biggest first (GROUP BY + ORDER BY)
    public Map<String, BigDecimal> expenseTotalsByCategory(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT category, SUM(amount) AS total FROM transactions "
                + "WHERE type = 'EXPENSE' AND transaction_date BETWEEN ? AND ? "
                + "GROUP BY category ORDER BY total DESC";
        // LinkedHashMap keeps the order the rows arrived in (highest total first)
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDate(1, Date.valueOf(from));
            stmt.setDate(2, Date.valueOf(to));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    totals.put(rs.getString("category"), rs.getBigDecimal("total"));
                }
            }
        }
        return totals;
    }

    // Fills the 5 ? placeholders shared by INSERT and UPDATE
    private void setFields(PreparedStatement stmt, Transaction t) throws SQLException {
        stmt.setString(1, t.getType().name());
        stmt.setBigDecimal(2, t.getAmount());
        stmt.setString(3, t.getCategory());
        stmt.setString(4, t.getDescription());
        stmt.setDate(5, Date.valueOf(t.getDate()));
    }

    // Turns the current ResultSet row into a Transaction object
    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getInt("id"),
                TransactionType.valueOf(rs.getString("type")),
                rs.getBigDecimal("amount"),
                rs.getString("category"),
                rs.getString("description"),
                rs.getDate("transaction_date").toLocalDate());
    }
}
