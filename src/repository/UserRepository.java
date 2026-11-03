package repository;

import db.CRUD;
import db.Database;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public final class UserRepository {
    public record Credentials(long id, String passwordHash) { }

    private final Database database;
    private final CRUD crud = new CRUD();

    public UserRepository(Database database) {
        this.database = database;
    }

    public long insert(String email, String passwordHash) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO users(email, password_hash) VALUES (?, ?)", email, passwordHash);
        }
    }

    public Optional<Credentials> findByEmail(String email) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection, "SELECT id, password_hash FROM users WHERE email = ?",
                    row -> new Credentials(row.getLong("id"), row.getString("password_hash")), email)
                    .stream().findFirst();
        }
    }
}
