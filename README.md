# Expense Tracker

A personal expense tracker that answers a simple question: **"Where does my money go every month, and how much am I saving?"**

You record income and expenses, put them into categories, and see a monthly summary with total income, total expenses, balance and the category you spent the most on.

Built with **Java 17, Spring Boot (web layer only), plain JDBC and MySQL**, with a simple HTML/CSS/JavaScript front end.

![Dashboard](docs/screenshot.jpg)

## Features

- Add, edit and delete income/expense transactions (delete asks for confirmation)
- Predefined categories: Salary, Food, Travel, Rent, Shopping, Education, Entertainment, Other
- Transaction history table, newest first
- Filter by date range, category and type
- Monthly summary: total income, total expenses, balance, highest spending category, spending per category
- Input validation in Java (clear error messages) and in MySQL (CHECK constraints)

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Web layer | Spring Boot 3 (`@RestController` only) |
| Database access | JDBC with `PreparedStatement` (no ORM) |
| Database | MySQL 8 |
| Front end | HTML, CSS, plain JavaScript (`fetch`) |
| Tests | JUnit 5 |
| Build | Maven |

## Architecture

```
Browser (index.html + app.js)
      │  HTTP + JSON
      ▼
TransactionController   presentation: maps URLs to Java methods, turns errors into 400/500 responses
      ▼
TransactionManager      business logic: validation, monthly summary
      ▼
TransactionDao          database layer: all SQL, using PreparedStatement
      ▼
DatabaseConnection  →  MySQL
```

## Project structure

```
expense-tracker/
├── database/
│   ├── schema.sql            creates the database and the transactions table
│   └── sample_data.sql       10 sample transactions (Nov–Dec 2026)
├── src/main/java/com/expensetracker/
│   ├── ExpenseTrackerApplication.java   entry point, starts Spring Boot
│   ├── model/
│   │   ├── Transaction.java             one row of the transactions table
│   │   ├── TransactionType.java         enum: INCOME, EXPENSE
│   │   └── MonthlySummary.java          result of the monthly summary
│   ├── dao/
│   │   ├── DatabaseConnection.java      opens JDBC connections (settings from environment variables)
│   │   └── TransactionDao.java          INSERT / SELECT / UPDATE / DELETE / SUM / COUNT / GROUP BY
│   ├── service/
│   │   └── TransactionManager.java      validation and summary calculations
│   └── ui/
│       └── TransactionController.java   REST endpoints used by the web page
├── src/main/resources/static/
│   ├── index.html, style.css, app.js    the web page
├── src/test/java/com/expensetracker/    JUnit tests
└── pom.xml                              Maven build file
```

## Database

One table:

```sql
CREATE TABLE transactions (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    type             VARCHAR(10)    NOT NULL,   -- 'INCOME' or 'EXPENSE'
    amount           DECIMAL(10, 2) NOT NULL,   -- exact money values, must be > 0
    category         VARCHAR(20)    NOT NULL,   -- one of the predefined categories
    description      VARCHAR(255),
    transaction_date DATE           NOT NULL
    -- plus CHECK constraints on type, amount and category
);
```

## How to run

**Requirements:** Java 17+, Maven 3.9+, MySQL 8.0.16+

1. Create the database and load sample data:
   ```
   mysql -u root -p < database/schema.sql
   mysql -u root -p < database/sample_data.sql
   ```
   PowerShell does not support `<`, so use this instead:
   ```
   Get-Content database\schema.sql, database\sample_data.sql | mysql -u root -p
   ```
2. Set your MySQL password as an environment variable (it is never stored in the code).
   PowerShell:
   ```
   $env:DB_PASSWORD = "your-mysql-password"
   ```
   Optional: `DB_URL` (default `jdbc:mysql://localhost:3306/expense_tracker`) and `DB_USER` (default `root`).
3. Start the app:
   ```
   mvn spring-boot:run
   ```
4. Open http://localhost:8080

## REST API

| Method | URL | Description |
|---|---|---|
| GET | `/api/transactions?from=&to=&category=&type=` | List transactions; all filters optional |
| POST | `/api/transactions` | Add a transaction (JSON body) |
| PUT | `/api/transactions/{id}` | Update a transaction |
| DELETE | `/api/transactions/{id}` | Delete a transaction |
| GET | `/api/summary?month=2026-11` | Monthly summary |
| GET | `/api/categories` | List of categories |

Example body:

```json
{ "type": "EXPENSE", "amount": "250.00", "category": "Food", "description": "Lunch", "date": "2026-12-04" }
```

Invalid input returns `400` with `{"error": "Amount must be greater than zero"}`.

## Tests

```
mvn test
```

22 JUnit 5 tests:

- **Validation tests**: invalid amounts, categories and missing fields. No database needed.
- **Integration tests**: add, update, delete, filter and the monthly summary, run against real MySQL.
- **Controller tests**: bad input gives a 400 with the message; a database error gives a 500 without internal details.

The tests use a separate database, `expense_tracker_test`, which is created automatically and reset before each test. Your real data is never touched.

## Limitations and possible improvements

This is a learning project for a single user running on their own machine. Not included:

- User accounts / login
- Pagination for very large transaction lists
- Connection pooling (a new connection is opened per database call)
- Custom categories and budgets
- Export to CSV
