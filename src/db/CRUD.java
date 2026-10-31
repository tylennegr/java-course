package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class CRUD {
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet result) throws SQLException;
    }

    public <T> List<T> select(Connection connection, String sql, RowMapper<T> mapper,
                              Object... parameters) throws SQLException {
        List<T> rows = new ArrayList<>();
        try (PreparedStatement statement = prepare(connection, sql, false, parameters);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                rows.add(mapper.map(result));
            }
        }
        return rows;
    }

    public int update(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, false, parameters)) {
            return statement.executeUpdate();
        }
    }

    public int delete(Connection connection, String sql, Object... parameters) throws SQLException {
        return update(connection, sql, parameters);
    }

    public long insert(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, true, parameters)) {
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("База данных не вернула идентификатор");
        }
    }

    private PreparedStatement prepare(Connection connection, String sql, boolean returnGeneratedKeys,
                                      Object... parameters) throws SQLException {
        PreparedStatement statement = returnGeneratedKeys
                ? connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                : connection.prepareStatement(sql);
        try {
            bind(statement, parameters);
            return statement;
        } catch (SQLException | RuntimeException exception) {
            statement.close();
            throw exception;
        }
    }

    private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
        for (int i = 0; i < parameters.length; i++) {
            Object parameter = parameters[i];
            if (parameter instanceof LocalDate date) {
                parameter = java.sql.Date.valueOf(date);
            } else if (parameter instanceof LocalDateTime dateTime) {
                parameter = java.sql.Timestamp.valueOf(dateTime);
            }
            statement.setObject(i + 1, parameter);
        }
    }
}
