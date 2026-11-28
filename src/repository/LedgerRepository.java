package repository;

import db.CRUD;
import db.Database;
import model.CategoryTotal;
import model.DatedTotals;
import model.Entry;
import model.Totals;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class LedgerRepository {
    private static final String TOTALS = "COALESCE(SUM(CASE WHEN kind = 'INCOME' THEN amount ELSE 0 END), 0) AS income, "
            + "COALESCE(SUM(CASE WHEN kind = 'EXPENSE' THEN amount ELSE 0 END), 0) AS expense ";
    private final Database database;
    private final CRUD crud;
    private final CategoryRepository categories = new CategoryRepository();

    public LedgerRepository() {
        this.database = new Database();
        this.crud = new CRUD();
    }

    public long addEntry(long userId, long accountId, long categoryId, String kind, BigDecimal amount,
                         LocalDate date, String note) throws SQLException {
        String sql = "INSERT INTO finance_transactions(user_id, account_id, category_id, kind, amount, occurred_on, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        return database.inTransaction(connection -> {
            validateRelations(connection, userId, accountId, categoryId, kind);
            return crud.insert(connection, sql, userId, accountId, categoryId, kind, amount, date, note);
        });
    }

    public int updateEntry(long userId, long entryId, long accountId, long categoryId, String kind,
                            BigDecimal amount, LocalDate date, String note) throws SQLException {
        String sql = "UPDATE finance_transactions SET account_id = ?, category_id = ?, kind = ?, amount = ?, "
                + "occurred_on = ?, note = ? WHERE id = ? AND user_id = ?";
        return database.inTransaction(connection -> {
            validateRelations(connection, userId, accountId, categoryId, kind);
            return crud.update(connection, sql, accountId, categoryId, kind, amount, date, note, entryId, userId);
        });
    }

    public int deleteEntry(long userId, long entryId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.delete(connection, "DELETE FROM finance_transactions WHERE id = ? AND user_id = ?", entryId, userId);
        }
    }

    public List<Entry> getEntries(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT id, account_id, category_id, kind, amount, occurred_on, note "
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ? "
                + "ORDER BY occurred_on DESC, id DESC";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Entry(result.getLong("id"), result.getLong("account_id"),
                    result.getLong("category_id"), result.getString("kind"), result.getBigDecimal("amount"),
                    result.getDate("occurred_on").toLocalDate(), result.getString("note")), userId, from, to);
        }
    }

    public Totals getTotals(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT " + TOTALS + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ?";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Totals(result.getBigDecimal("income"),
                    result.getBigDecimal("expense")), userId, from, to).getFirst();
        }
    }

    public List<DatedTotals> getPeriodTotals(long userId, LocalDate from, LocalDate to, boolean monthly)
            throws SQLException {
        String group = monthly ? "YEAR(occurred_on), MONTH(occurred_on)" : "YEARWEEK(occurred_on, 3)";
        String sql = "SELECT MIN(occurred_on) AS first_operation, " + TOTALS
                + "FROM finance_transactions WHERE user_id = ? AND occurred_on BETWEEN ? AND ? "
                + "GROUP BY " + group + " ORDER BY first_operation";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new DatedTotals(result.getDate("first_operation").toLocalDate(),
                    new Totals(result.getBigDecimal("income"), result.getBigDecimal("expense"))), userId, from, to);
        }
    }

    public List<CategoryTotal> getTotalsByCategory(long userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT c.name, t.kind, SUM(t.amount) AS amount "
                + "FROM finance_transactions t JOIN categories c ON c.id = t.category_id "
                + "WHERE t.user_id = ? AND t.occurred_on BETWEEN ? AND ? "
                + "GROUP BY c.id, c.name, t.kind ORDER BY t.kind, amount DESC";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new CategoryTotal(result.getString("name"),
                    result.getString("kind"), result.getBigDecimal("amount")), userId, from, to);
        }
    }

    private void validateRelations(Connection connection, long userId, long accountId, long categoryId, String kind)
            throws SQLException {
        if (crud.select(connection, "SELECT 1 FROM accounts WHERE id = ? AND user_id = ?",
                result -> 1, accountId, userId).isEmpty()) {
            throw new IllegalArgumentException("Счёт не принадлежит пользователю");
        }
        if (categories.lockKind(connection, userId, categoryId).filter(kind::equals).isEmpty()) {
            throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
        }
    }

    public Optional<Entry> findById(long userId, long entryId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection,
                    "SELECT id, account_id, category_id, kind, amount, occurred_on, note FROM finance_transactions WHERE id = ? AND user_id = ?",
                    result -> new Entry(result.getLong("id"), result.getLong("account_id"),
                            result.getLong("category_id"), result.getString("kind"), result.getBigDecimal("amount"),
                            result.getDate("occurred_on").toLocalDate(), result.getString("note")), entryId, userId)
                    .stream().findFirst();
        }
    }

}
