package repository;

import db.CRUD;
import db.Database;
import model.Category;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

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

    public boolean rename(long userId, long categoryId, String name) throws SQLException {
        try (Connection connection = database.connect()) {
            int changed = crud.update(connection, "UPDATE categories SET name = ? WHERE id = ? AND user_id = ?",
                    name, categoryId, userId);
            return changed > 0 || !crud.select(connection,
                    "SELECT 1 FROM categories WHERE id = ? AND user_id = ?", row -> 1, categoryId, userId).isEmpty();
        }
    }

    public boolean deleteUnused(long userId, long categoryId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.delete(connection, "DELETE FROM categories WHERE id = ? AND user_id = ? "
                    + "AND NOT EXISTS (SELECT 1 FROM finance_transactions WHERE category_id = ?) "
                    + "AND NOT EXISTS (SELECT 1 FROM budgets WHERE category_id = ?)",
                    categoryId, userId, categoryId, categoryId) > 0;
        }
    }
}
