package com.expensetracker;

import com.expensetracker.dao.DatabaseConnection;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

// Puts the test database back to a known state: an empty table plus the 10 sample rows.
// Reuses database/schema.sql and database/sample_data.sql so tests and the real app share one table definition.
public class TestDatabase {

    private static final String TEST_DB = "expense_tracker_test";

    public static void reset() throws Exception {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Safety check: never wipe the real database by accident
            if (!TEST_DB.equals(conn.getCatalog())) {
                throw new IllegalStateException("Refusing to reset database '" + conn.getCatalog()
                        + "'. Run the tests with 'mvn test' so they use " + TEST_DB + ".");
            }
            runScript(stmt, "database/schema.sql");
            runScript(stmt, "database/sample_data.sql");
        }
    }

    // Runs each statement of a .sql file, skipping comments and the lines that
    // would switch to the real database (CREATE DATABASE / USE).
    private static void runScript(Statement stmt, String file) throws Exception {
        String script = Files.readString(Path.of(file));
        for (String part : script.split(";")) {
            String sql = part.replaceAll("(?m)^\\s*--.*$", "").trim();
            if (sql.isEmpty() || sql.startsWith("CREATE DATABASE") || sql.startsWith("USE ")) {
                continue;
            }
            stmt.execute(sql);
        }
    }
}
