package auth;

import db.CRUD;
import db.Database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Users {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private final Database database;
    private final CRUD crud;
    private final Passwords passwords;

    public Users(Database database, Passwords passwords) {
        this.database = database;
        this.crud = new CRUD();
        this.passwords = passwords;
    }

    public long register(String email, String password) throws SQLException {
        String normalized = normalizeEmail(email);
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Пароль должен содержать не менее 8 символов");
        }
        String sql = "INSERT INTO users(email, password_hash) VALUES (?, ?)";
        try (Connection connection = database.connect()) {
            return crud.insert(connection, sql, normalized, passwords.hash(password));
        }
    }

    public long authenticate(String email, String password) throws SQLException {
        String sql = "SELECT id, password_hash FROM users WHERE email = ?";
        String normalized = normalizeEmail(email);
        try (Connection connection = database.connect()) {
            List<Long> userIds = crud.select(connection, sql, result -> {
                if (password == null || !passwords.matches(password, result.getString("password_hash"))) {
                    throw new IllegalArgumentException("Неверная почта или пароль");
                }
                return result.getLong("id");
            }, normalized);
            if (!userIds.isEmpty()) {
                return userIds.getFirst();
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
