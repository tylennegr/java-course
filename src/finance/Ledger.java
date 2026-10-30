package finance;

import db.Database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class Ledger {
    public record Entry(long id, long accountId, long categoryId, String kind, BigDecimal amount,
                        LocalDate date, String note) {
    }

    public record Totals(BigDecimal income, BigDecimal expense) {
        public BigDecimal balance() {
            return income.subtract(expense);
        }
    }

    public record BudgetStatus(long categoryId, String category, BigDecimal limit, BigDecimal spent) {
        public BigDecimal remaining() {
            return limit.subtract(spent);
        }
    }

    public record CategoryTotal(String category, String kind, BigDecimal amount) {
    }

    public long addEntry(long userId, long accountId, long categoryId, String kind, BigDecimal amount,
                         LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        String sql = "INSERT INTO finance_transactions(user_id, account_id, category_id, kind, amount, occurred_on, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = Database.connect()) {
            validateRelations(connection, userId, accountId, categoryId, kind);
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bindEntry(statement, userId, accountId, categoryId, kind, amount, date, note);
                statement.executeUpdate();
                return Database.generatedId(statement);
            }
        }
    }

    public void updateEntry(long userId, long entryId, long accountId, long categoryId, String kind,
                            BigDecimal amount, LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        String sql = "UPDATE finance_transactions SET account_id = ?, category_id = ?, kind = ?, amount = ?, "
                + "occurred_on = ?, note = ? WHERE id = ? AND user_id = ?";
        try (Connection connection = Database.connect()) {
            validateRelations(connection, userId, accountId, categoryId, kind);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, accountId);
                statement.setLong(2, categoryId);
                statement.setString(3, kind);
                statement.setBigDecimal(4, amount);
                statement.setDate(5, Date.valueOf(date));
                statement.setString(6, note);
                statement.setLong(7, entryId);
                statement.setLong(8, userId);
                requireUpdated(statement.executeUpdate());
            }
        }
    }

    public void deleteEntry(long userId, long entryId) throws SQLException {
        String sql = "DELETE FROM finance_transactions WHERE id = ? AND user_id = ?";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, entryId);
            statement.setLong(2, userId);
            requireUpdated(statement.executeUpdate());
        }
    }

    public List<Entry> entries(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT id, account_id, category_id, kind, amount, occurred_on, note "
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ? "
                + "ORDER BY occurred_on, id";
        List<Entry> entries = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    entries.add(new Entry(result.getLong("id"), result.getLong("account_id"),
                            result.getLong("category_id"), result.getString("kind"),
                            result.getBigDecimal("amount"), result.getDate("occurred_on").toLocalDate(),
                            result.getString("note")));
                }
            }
        }
        return entries;
    }

    public Totals totals(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT COALESCE(SUM(CASE WHEN kind = 'INCOME' THEN amount ELSE 0 END), 0) AS income, "
                + "COALESCE(SUM(CASE WHEN kind = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense "
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ?";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return new Totals(result.getBigDecimal("income"), result.getBigDecimal("expense"));
            }
        }
    }

    public List<CategoryTotal> totalsByCategory(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT c.name, t.kind, SUM(t.amount) AS amount "
                + "FROM finance_transactions t JOIN categories c ON c.id = t.category_id "
                + "WHERE t.user_id = ? AND t.occurred_on BETWEEN ? AND ? "
                + "GROUP BY c.id, c.name, t.kind ORDER BY t.kind, amount DESC";
        List<CategoryTotal> totals = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setDate(2, Date.valueOf(from));
            statement.setDate(3, Date.valueOf(to));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    totals.add(new CategoryTotal(result.getString("name"), result.getString("kind"),
                            result.getBigDecimal("amount")));
                }
            }
        }
        return totals;
    }

    public void setBudget(long userId, long categoryId, LocalDate monthStart, BigDecimal limit) throws SQLException {
        if (monthStart == null || monthStart.getDayOfMonth() != 1 || limit == null || limit.signum() <= 0) {
            throw new IllegalArgumentException("Укажите первый день месяца и положительный лимит");
        }
        String sql = "INSERT INTO budgets(user_id, category_id, month_start, limit_amount) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE limit_amount = VALUES(limit_amount)";
        try (Connection connection = Database.connect()) {
            validateCategory(connection, userId, categoryId, "EXPENSE");
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, userId);
                statement.setLong(2, categoryId);
                statement.setDate(3, Date.valueOf(monthStart));
                statement.setBigDecimal(4, limit);
                statement.executeUpdate();
            }
        }
    }

    public List<BudgetStatus> budgets(long userId, LocalDate monthStart) throws SQLException {
        if (monthStart == null || monthStart.getDayOfMonth() != 1) {
            throw new IllegalArgumentException("Укажите первый день месяца");
        }
        String sql = "SELECT b.category_id, c.name, b.limit_amount, COALESCE(SUM(t.amount), 0) AS spent "
                + "FROM budgets b JOIN categories c ON c.id = b.category_id "
                + "LEFT JOIN finance_transactions t ON t.category_id = b.category_id AND t.user_id = b.user_id "
                + "AND t.kind = 'EXPENSE' AND t.occurred_on >= ? AND t.occurred_on < ? "
                + "WHERE b.user_id = ? AND b.month_start = ("
                + "SELECT MAX(b2.month_start) FROM budgets b2 "
                + "WHERE b2.user_id = b.user_id AND b2.category_id = b.category_id AND b2.month_start <= ?) "
                + "GROUP BY b.category_id, c.name, b.limit_amount ORDER BY c.name";
        List<BudgetStatus> budgets = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(monthStart));
            statement.setDate(2, Date.valueOf(monthStart.plusMonths(1)));
            statement.setLong(3, userId);
            statement.setDate(4, Date.valueOf(monthStart));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    budgets.add(new BudgetStatus(result.getLong("category_id"), result.getString("name"),
                            result.getBigDecimal("limit_amount"), result.getBigDecimal("spent")));
                }
            }
        }
        return budgets;
    }

    private void validateRelations(Connection connection, long userId, long accountId, long categoryId,
                                   String kind) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM accounts WHERE id = ? AND user_id = ?")) {
            statement.setLong(1, accountId);
            statement.setLong(2, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("Счёт не принадлежит пользователю");
                }
            }
        }
        validateCategory(connection, userId, categoryId, kind);
    }

    private void validateCategory(Connection connection, long userId, long categoryId,
                                  String kind) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM categories WHERE id = ? AND user_id = ? AND kind = ?")) {
            statement.setLong(1, categoryId);
            statement.setLong(2, userId);
            statement.setString(3, kind);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
                }
            }
        }
    }

    private void bindEntry(PreparedStatement statement, long userId, long accountId, long categoryId,
                           String kind, BigDecimal amount, LocalDate date, String note) throws SQLException {
        statement.setLong(1, userId);
        statement.setLong(2, accountId);
        statement.setLong(3, categoryId);
        statement.setString(4, kind);
        statement.setBigDecimal(5, amount);
        statement.setDate(6, Date.valueOf(date));
        statement.setString(7, note);
    }

    private void validateEntry(String kind, BigDecimal amount, LocalDate date) {
        Categories.requireKind(kind);
        if (amount == null || amount.signum() <= 0 || date == null) {
            throw new IllegalArgumentException("Укажите положительную сумму и дату");
        }
    }

    private void requirePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Укажите корректный период");
        }
    }

    private void requireUpdated(int updated) {
        if (updated == 0) {
            throw new IllegalArgumentException("Операция не найдена");
        }
    }
}
