package finance;

import db.Database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class Accounts {
    private final Database database;

    public Accounts(Database database) {
        this.database = database;
    }

    public record Account(long id, String name, BigDecimal balance) {
    }

    public long addAccount(long userId, String name, BigDecimal initialBalance) throws SQLException {
        requireName(name);
        if (initialBalance == null) {
            throw new IllegalArgumentException("Укажите начальный остаток");
        }
        String sql = "INSERT INTO accounts(user_id, name, initial_balance) VALUES (?, ?, ?)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, name.trim());
            statement.setBigDecimal(3, initialBalance);
            statement.executeUpdate();
            return database.generatedId(statement);
        }
    }

    public List<Account> accounts(long userId) throws SQLException {
        String sql = "SELECT a.id, a.name, a.initial_balance + COALESCE(SUM(CASE "
                + "WHEN t.kind = 'INCOME' THEN t.amount WHEN t.kind = 'EXPENSE' THEN -t.amount ELSE 0 END), 0) AS balance "
                + "FROM accounts a LEFT JOIN finance_transactions t ON t.account_id = a.id "
                + "WHERE a.user_id = ? GROUP BY a.id, a.name, a.initial_balance ORDER BY a.id";
        List<Account> accounts = new ArrayList<>();
        try (Connection connection = database.connect();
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

    private void requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название не может быть пустым");
        }
    }
}
