package ru.tylennegr.finance;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class Catalog {
    public record Account(long id, String name, BigDecimal balance) {
    }

    public record Category(long id, String name, String kind) {
    }

    public long addAccount(long userId, String name, BigDecimal initialBalance) throws SQLException {
        requireName(name);
        if (initialBalance == null) {
            throw new IllegalArgumentException("Укажите начальный остаток");
        }
        String sql = "INSERT INTO accounts(user_id, name, initial_balance) VALUES (?, ?, ?)";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, name.trim());
            statement.setBigDecimal(3, initialBalance);
            statement.executeUpdate();
            return generatedId(statement);
        }
    }

    public List<Account> accounts(long userId) throws SQLException {
        String sql = "SELECT a.id, a.name, a.initial_balance + COALESCE(SUM(CASE "
                + "WHEN t.kind = 'INCOME' THEN t.amount WHEN t.kind = 'EXPENSE' THEN -t.amount ELSE 0 END), 0) AS balance "
                + "FROM accounts a LEFT JOIN finance_transactions t ON t.account_id = a.id "
                + "WHERE a.user_id = ? GROUP BY a.id, a.name, a.initial_balance ORDER BY a.id";
        List<Account> accounts = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    accounts.add(new Account(result.getLong("id"), result.getString("name"),
                            result.getBigDecimal("balance")));
                }
            }
        }
        return accounts;
    }

    public long addCategory(long userId, String name, String kind) throws SQLException {
        requireName(name);
        String normalizedKind = requireKind(kind);
        String sql = "INSERT INTO categories(user_id, name, kind) VALUES (?, ?, ?)";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, name.trim());
            statement.setString(3, normalizedKind);
            statement.executeUpdate();
            return generatedId(statement);
        }
    }

    public List<Category> categories(long userId) throws SQLException {
        String sql = "SELECT id, name, kind FROM categories WHERE user_id = ? ORDER BY kind, name";
        List<Category> categories = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    categories.add(new Category(result.getLong("id"), result.getString("name"),
                            result.getString("kind")));
                }
            }
        }
        return categories;
    }

    static String requireKind(String kind) {
        if (!"INCOME".equals(kind) && !"EXPENSE".equals(kind)) {
            throw new IllegalArgumentException("Тип должен быть INCOME или EXPENSE");
        }
        return kind;
    }

    static long generatedId(PreparedStatement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
        }
        throw new SQLException("База данных не вернула идентификатор");
    }

    private static void requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название не может быть пустым");
        }
    }
}
