package service;

import db.CRUD;
import db.Database;
import model.BudgetStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class BudgetService {
    private final Database database;
    private final CRUD crud;

    public BudgetService() {
        this.database = new Database();
        this.crud = new CRUD();
    }

    public void setBudget(long userId, long categoryId, BigDecimal limit) throws SQLException {
        if (limit == null || limit.signum() <= 0) {
            throw new IllegalArgumentException("Укажите положительный лимит");
        }
        String sql = "INSERT INTO budgets(user_id, category_id, month_start, limit_amount) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE limit_amount = VALUES(limit_amount)";
        try (Connection connection = database.connect()) {
            if (crud.select(connection, "SELECT 1 FROM categories WHERE id = ? AND user_id = ? AND kind = ?",
                    result -> 1, categoryId, userId, "EXPENSE").isEmpty()) {
                throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
            }
            crud.update(connection, sql, userId, categoryId, LocalDate.now(), limit);
        }
    }

    public List<BudgetStatus> getBudgets(long userId, LocalDate monthStart) throws SQLException {
        if (monthStart == null || monthStart.getDayOfMonth() != 1) {
            throw new IllegalArgumentException("Укажите первый день месяца");
        }
        String sql = "SELECT b.category_id, c.name, b.limit_amount, COALESCE(SUM(t.amount), 0) AS spent "
                + "FROM budgets b JOIN categories c ON c.id = b.category_id "
                + "LEFT JOIN finance_transactions t ON t.category_id = b.category_id AND t.user_id = b.user_id "
                + "AND t.kind = 'EXPENSE' AND t.occurred_on >= ? AND t.occurred_on < ? "
                + "WHERE b.user_id = ? AND b.month_start = ("
                + "SELECT MAX(b2.month_start) FROM budgets b2 "
                + "WHERE b2.user_id = b.user_id AND b2.category_id = b.category_id AND b2.month_start < ?) "
                + "GROUP BY b.category_id, c.name, b.limit_amount ORDER BY c.name";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new BudgetStatus(result.getLong("category_id"),
                    result.getString("name"), result.getBigDecimal("limit_amount"), result.getBigDecimal("spent")),
                    monthStart, monthStart.plusMonths(1), userId, monthStart.plusMonths(1));
        }
    }
}
