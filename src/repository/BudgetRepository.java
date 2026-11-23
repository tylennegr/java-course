package repository;

import db.CRUD;
import db.Database;
import model.BudgetStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class BudgetRepository {
    private final Database database = new Database();
    private final CRUD crud = new CRUD();

    public boolean ownsExpenseCategory(long userId, long categoryId) throws SQLException {
        try (Connection connection = database.connect()) {
            return !crud.select(connection, "SELECT 1 FROM categories WHERE id = ? AND user_id = ? AND kind = ?",
                    result -> 1, categoryId, userId, "EXPENSE").isEmpty();
        }
    }

    public void setBudget(long userId, long categoryId, LocalDate effectiveDate, BigDecimal limit) throws SQLException {
        String sql = "INSERT INTO budgets(user_id, category_id, month_start, limit_amount, is_active) VALUES (?, ?, ?, ?, TRUE) "
                + "ON DUPLICATE KEY UPDATE limit_amount = VALUES(limit_amount), is_active = TRUE";
        try (Connection connection = database.connect()) {
            crud.update(connection, sql, userId, categoryId, effectiveDate, limit);
        }
    }

    public boolean cancelBudget(long userId, long categoryId, LocalDate effectiveDate) throws SQLException {
        return changeActiveBudget(userId, categoryId, effectiveDate, null, false);
    }

    public boolean updateBudget(long userId, long categoryId, LocalDate effectiveDate, BigDecimal limit)
            throws SQLException {
        return changeActiveBudget(userId, categoryId, effectiveDate, limit, true);
    }

    private boolean changeActiveBudget(long userId, long categoryId, LocalDate effectiveDate, BigDecimal limit,
                                       boolean active) throws SQLException {
        String sql = "INSERT INTO budgets(user_id, category_id, month_start, limit_amount, is_active) "
                + "SELECT b.user_id, b.category_id, ?, COALESCE(?, b.limit_amount), ? FROM budgets b "
                + "JOIN categories c ON c.id = b.category_id AND c.user_id = b.user_id AND c.kind = 'EXPENSE' "
                + "WHERE b.user_id = ? AND b.category_id = ? AND b.is_active = TRUE "
                + "AND b.month_start = (SELECT MAX(b2.month_start) FROM budgets b2 "
                + "WHERE b2.user_id = b.user_id AND b2.category_id = b.category_id AND b2.month_start <= ?) "
                + "ON DUPLICATE KEY UPDATE limit_amount = VALUES(limit_amount), is_active = VALUES(is_active)";
        try (Connection connection = database.connect()) {
            return crud.update(connection, sql, effectiveDate, limit, active, userId, categoryId, effectiveDate) > 0;
        }
    }

    public List<BudgetStatus> getBudgets(long userId, LocalDate monthStart) throws SQLException {
        String sql = "SELECT b.category_id, c.name, b.limit_amount, COALESCE(SUM(t.amount), 0) AS spent "
                + "FROM budgets b JOIN categories c ON c.id = b.category_id "
                + "LEFT JOIN finance_transactions t ON t.category_id = b.category_id AND t.user_id = b.user_id "
                + "AND t.kind = 'EXPENSE' AND t.occurred_on >= ? AND t.occurred_on < ? "
                + "WHERE b.user_id = ? AND b.is_active = TRUE AND b.month_start = ("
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
