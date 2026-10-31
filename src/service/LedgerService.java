package service;

import db.CRUD;
import db.Database;
import model.CategoryTotal;
import model.Entry;
import model.Totals;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class LedgerService {
    private final Database database;
    private final CRUD crud;
    private final CategoryService categories;

    public LedgerService() {
        this.database = new Database();
        this.crud = new CRUD();
        this.categories = new CategoryService();
    }

    public long addEntry(long userId, long accountId, long categoryId, String kind, BigDecimal amount,
                         LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        String sql = "INSERT INTO finance_transactions(user_id, account_id, category_id, kind, amount, occurred_on, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.connect()) {
            validateRelations(connection, userId, accountId, categoryId, kind);
            return crud.insert(connection, sql, userId, accountId, categoryId, kind, amount, date, note);
        }
    }

    public void updateEntry(long userId, long entryId, long accountId, long categoryId, String kind,
                            BigDecimal amount, LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        String sql = "UPDATE finance_transactions SET account_id = ?, category_id = ?, kind = ?, amount = ?, "
                + "occurred_on = ?, note = ? WHERE id = ? AND user_id = ?";
        try (Connection connection = database.connect()) {
            validateRelations(connection, userId, accountId, categoryId, kind);
            requireUpdated(crud.update(connection, sql, accountId, categoryId, kind, amount, date, note,
                    entryId, userId));
        }
    }

    public void deleteEntry(long userId, long entryId) throws SQLException {
        try (Connection connection = database.connect()) {
            requireUpdated(crud.delete(connection, "DELETE FROM finance_transactions WHERE id = ? AND user_id = ?",
                    entryId, userId));
        }
    }

    public List<Entry> getEntries(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT id, account_id, category_id, kind, amount, occurred_on, note "
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ? "
                + "ORDER BY occurred_on, id";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Entry(result.getLong("id"), result.getLong("account_id"),
                    result.getLong("category_id"), result.getString("kind"), result.getBigDecimal("amount"),
                    result.getDate("occurred_on").toLocalDate(), result.getString("note")), userId, from, to);
        }
    }

    public Totals getTotals(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT COALESCE(SUM(CASE WHEN kind = 'INCOME' THEN amount ELSE 0 END), 0) AS income, "
                + "COALESCE(SUM(CASE WHEN kind = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense "
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ?";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Totals(result.getBigDecimal("income"),
                    result.getBigDecimal("expense")), userId, from, to).getFirst();
        }
    }

    public List<CategoryTotal> getTotalsByCategory(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        String sql = "SELECT c.name, t.kind, SUM(t.amount) AS amount "
                + "FROM finance_transactions t JOIN categories c ON c.id = t.category_id "
                + "WHERE t.user_id = ? AND t.occurred_on BETWEEN ? AND ? "
                + "GROUP BY c.id, c.name, t.kind ORDER BY t.kind, amount DESC";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new CategoryTotal(result.getString("name"),
                    result.getString("kind"), result.getBigDecimal("amount")), userId, from, to);
        }
    }

    private void validateRelations(Connection connection, long userId, long accountId, long categoryId,
                                   String kind) throws SQLException {
        if (crud.select(connection, "SELECT 1 FROM accounts WHERE id = ? AND user_id = ?",
                result -> 1, accountId, userId).isEmpty()) {
            throw new IllegalArgumentException("Счёт не принадлежит пользователю");
        }
        validateCategory(connection, userId, categoryId, kind);
    }

    private void validateCategory(Connection connection, long userId, long categoryId,
                                  String kind) throws SQLException {
        if (crud.select(connection, "SELECT 1 FROM categories WHERE id = ? AND user_id = ? AND kind = ?",
                result -> 1, categoryId, userId, kind).isEmpty()) {
            throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
        }
    }

    private void validateEntry(String kind, BigDecimal amount, LocalDate date) {
        categories.requireKind(kind);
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
