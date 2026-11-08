package db;

import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public final class Database {
    private static final HikariDataSource pool = createPool();

    public Database() {
    }

    public Connection connect() throws SQLException {
        return pool.getConnection();
    }

    public static void closePool() {
        pool.close();
    }

    private static HikariDataSource createPool() {
        HikariDataSource source = new HikariDataSource();
        source.setPoolName("finance");
        source.setDriverClassName("com.mysql.cj.jdbc.Driver");
        source.setJdbcUrl(System.getenv().getOrDefault("DB_URL", "jdbc:mysql://127.127.126.1:3306/finance_course"));
        source.setUsername(System.getenv().getOrDefault("DB_USER", "root"));
        source.setPassword(System.getenv().getOrDefault("DB_PASSWORD", ""));
        source.setMaximumPoolSize(10);
        source.setMinimumIdle(0);
        source.setConnectionTimeout(10_000);
        source.setInitializationFailTimeout(-1);
        return source;
    }

}
