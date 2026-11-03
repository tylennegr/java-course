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
}
