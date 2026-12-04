package com.expensetracker.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Gives the rest of the application a JDBC connection to MySQL.
public class DatabaseConnection {

    // Read from environment variables so the password is never written in the code
    // (and never pushed to GitHub). The defaults suit a local MySQL install.
    private static final String URL =
            getEnv("DB_URL", "jdbc:mysql://localhost:3306/expense_tracker");
    private static final String USER = getEnv("DB_USER", "root");
    private static final String PASSWORD = getEnv("DB_PASSWORD", "");

    // ponytail: a new connection per call, fine for one user; use a connection pool if many users share the app
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
