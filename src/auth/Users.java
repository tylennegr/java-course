package auth;

import db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Users {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private final Database database;
    private final Passwords passwords;

    public Users(Database database, Passwords passwords) {
        this.database = database;
        this.passwords = passwords;
    }

    public long register(String email, String password) throws SQLException {
        String normalized = normalizeEmail(email);
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Пароль должен содержать не менее 8 символов");
        }
        String sql = "INSERT INTO users(email, password_hash) VALUES (?, ?)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, normalized);
            statement.setString(2, passwords.hash(password));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("База данных не вернула идентификатор пользователя");
    }

    public long authenticate(String email, String password) throws SQLException {
        String sql = "SELECT id, password_hash FROM users WHERE email = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizeEmail(email));
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && password != null && passwords.matches(password, result.getString("password_hash"))) {
                    return result.getLong("id");
                }
            }
        }
        throw new IllegalArgumentException("Неверная почта или пароль");
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Укажите корректную почту");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Укажите корректную почту");
        }
        return normalized;
    }
}
