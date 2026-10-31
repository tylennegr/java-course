package finance;

import db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public final class Categories {
    private final Database database;

    public Categories(Database database) {
        this.database = database;
    }

    public record Category(long id, String name, String kind) {
    }

    public long addCategory(long userId, String name, String kind) throws SQLException {
        requireName(name);
        String normalizedKind = requireKind(kind);
        String sql = "INSERT INTO categories(user_id, name, kind) VALUES (?, ?, ?)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, name.trim());
            statement.setString(3, normalizedKind);
            statement.executeUpdate();
            return database.generatedId(statement);
        }
    }

    public List<Category> categories(long userId) throws SQLException {
        String sql = "SELECT id, name, kind FROM categories WHERE user_id = ? ORDER BY kind, name";
        List<Category> categories = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    categories.add(new Category(result.getLong("id"), result.getString("name"),
                            result.getString("kind")));
                }
            }
        }
        return categories;
    }

    String requireKind(String kind) {
        if (!"INCOME".equals(kind) && !"EXPENSE".equals(kind)) {
            throw new IllegalArgumentException("Тип должен быть INCOME или EXPENSE");
        }
        return kind;
    }

    private void requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название не может быть пустым");
        }
    }
}
