package repository;

import db.CRUD;
import db.Database;
import model.Account;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class AccountRepository {
    private final Database database = new Database();
    private final CRUD crud = new CRUD();

    public long insert(long userId, String name, BigDecimal balance) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO accounts(user_id, name, initial_balance) VALUES (?, ?, ?)",
                    userId, name, balance);
        }
    }

    public List<Account> findAll(long userId) throws SQLException {
        String sql = "SELECT a.id, a.name, a.initial_balance + COALESCE(SUM(CASE "
                + "WHEN t.kind = 'INCOME' THEN t.amount WHEN t.kind = 'EXPENSE' THEN -t.amount ELSE 0 END), 0) AS balance "
                + "FROM accounts a LEFT JOIN finance_transactions t ON t.account_id = a.id "
                + "WHERE a.user_id = ? GROUP BY a.id, a.name, a.initial_balance ORDER BY a.id";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, row -> new Account(row.getLong("id"),
                    row.getString("name"), row.getBigDecimal("balance")), userId);
        }
    }
}
