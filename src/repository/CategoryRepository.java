package repository;

import db.CRUD;
import db.Database;
import model.Category;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class CategoryRepository {
    private final Database database = new Database();
    private final CRUD crud = new CRUD();

    public long insert(long userId, String name, String kind) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO categories(user_id, name, kind) VALUES (?, ?, ?)",
                    userId, name, kind);
        }
    }

    public List<Category> findAll(long userId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection, "SELECT id, name, kind FROM categories WHERE user_id = ? ORDER BY kind, name",
                    row -> new Category(row.getLong("id"), row.getString("name"), row.getString("kind")), userId);
        }
    }

    public boolean update(long userId, long categoryId, String name, String kind) throws SQLException {
        return database.inTransaction(connection -> {
            if (lockKind(connection, userId, categoryId).isEmpty()) {
                return false;
            }
            int changed = crud.update(connection, "UPDATE categories SET name = ?, kind = ? WHERE id = ? AND user_id = ? "
                    + "AND (kind = ? OR (NOT EXISTS (SELECT 1 FROM finance_transactions WHERE category_id = ?) "
                    + "AND NOT EXISTS (SELECT 1 FROM budgets WHERE category_id = ?)))",
                    name, kind, categoryId, userId, kind, categoryId, categoryId);
            return changed > 0 || !crud.select(connection,
                    "SELECT 1 FROM categories WHERE id = ? AND user_id = ? AND name = ? AND kind = ?",
                    row -> 1, categoryId, userId, name, kind).isEmpty();
        });
    }

    public boolean deleteUnused(long userId, long categoryId) throws SQLException {
        return database.inTransaction(connection -> {
            if (lockKind(connection, userId, categoryId).isEmpty()) {
                return false;
            }
            return crud.delete(connection, "DELETE FROM categories WHERE id = ? AND user_id = ? "
                    + "AND NOT EXISTS (SELECT 1 FROM finance_transactions WHERE category_id = ?) "
                    + "AND NOT EXISTS (SELECT 1 FROM budgets WHERE category_id = ?)",
                    categoryId, userId, categoryId, categoryId) > 0;
        });
    }

    Optional<String> lockKind(Connection connection, long userId, long categoryId) throws SQLException {
        return crud.select(connection, "SELECT kind FROM categories WHERE id = ? AND user_id = ? FOR UPDATE",
                row -> row.getString("kind"), categoryId, userId).stream().findFirst();
    }
}
