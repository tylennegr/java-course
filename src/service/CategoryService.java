package service;

import db.CRUD;
import db.Database;
import model.Category;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class CategoryService {
    private final Database database;
    private final CRUD crud;

    public CategoryService() {
        this.database = new Database();
        this.crud = new CRUD();
    }

    public long addCategory(long userId, String name, String kind) throws SQLException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название не может быть пустым");
        }
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO categories(user_id, name, kind) VALUES (?, ?, ?)",
                    userId, name.trim(), requireKind(kind));
        }
    }

    public List<Category> getCategories(long userId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection, "SELECT id, name, kind FROM categories WHERE user_id = ? ORDER BY kind, name",
                    result -> new Category(result.getLong("id"), result.getString("name"),
                            result.getString("kind")), userId);
        }
    }

    public String requireKind(String kind) {
        if (!"INCOME".equals(kind) && !"EXPENSE".equals(kind)) {
            throw new IllegalArgumentException("Тип должен быть INCOME или EXPENSE");
        }
        return kind;
    }
}
