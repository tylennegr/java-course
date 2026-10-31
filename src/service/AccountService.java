package service;

import db.CRUD;
import db.Database;
import model.Account;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class AccountService {
    private final Database database;
    private final CRUD crud;

    public AccountService() {
        this.database = new Database();
        this.crud = new CRUD();
    }

    public long addAccount(long userId, String name, BigDecimal initialBalance) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название не может быть пустым");
        }
        if (initialBalance == null) {
            throw new IllegalArgumentException("Укажите начальный остаток");
        }
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO accounts(user_id, name, initial_balance) VALUES (?, ?, ?)",
                    userId, name.trim(), initialBalance);
        }
    }

    public List<Account> getAccounts(long userId) throws SQLException {
        String sql = "SELECT a.id, a.name, a.initial_balance + COALESCE(SUM(CASE "
                + "WHEN t.kind = 'INCOME' THEN t.amount WHEN t.kind = 'EXPENSE' THEN -t.amount ELSE 0 END), 0) AS balance "
                + "FROM accounts a LEFT JOIN finance_transactions t ON t.account_id = a.id "
                + "WHERE a.user_id = ? GROUP BY a.id, a.name, a.initial_balance ORDER BY a.id";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Account(result.getLong("id"),
                    result.getString("name"), result.getBigDecimal("balance")), userId);
        }
    }
}
