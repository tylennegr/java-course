package auth;

import repository.UserRepository;
import db.Database;

import java.sql.SQLException;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Users {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private final UserRepository repository;
    private final Passwords passwords;

    public Users(Database database, Passwords passwords) {
        this.repository = new UserRepository(database);
        this.passwords = passwords;
    }

    public long register(String email, String password) throws SQLException {
        String normalized = normalizeEmail(email);
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Пароль должен содержать не менее 8 символов");
        }
        return repository.insert(normalized, passwords.hash(password));
    }

    public long authenticate(String email, String password) throws SQLException {
        var credentials = repository.findByEmail(normalizeEmail(email));
        if (credentials.isEmpty() || password == null
                || !passwords.matches(password, credentials.get().getPasswordHash())) {
            throw new IllegalArgumentException("Неверная почта или пароль");
        }
        return credentials.get().getId();
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Укажите корректную почту");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 255 || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Укажите корректную почту");
        }
        return normalized;
    }
}
