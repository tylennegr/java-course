package repository;

import db.CRUD;
import db.Database;
import model.Asset;
import model.PositionData;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public final class PortfolioRepository {
    private static final int MYSQL_VALUE_OUT_OF_RANGE = 1264;
    private final Database database = new Database();
    private final CRUD crud = new CRUD();

    public void addPositionWithAsset(long userId, String ticker, String board, String name, String type,
                                     BigDecimal quantity, BigDecimal purchasePrice) throws SQLException {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                long assetId = crud.insert(connection, "INSERT INTO assets(ticker, board, name, asset_type) VALUES (?, ?, ?, ?) "
                                + "ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)",
                        ticker, board, name, type);
                addPosition(connection, userId, assetId, quantity, purchasePrice);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
    }

    public List<Asset> getAssets(long userId) throws SQLException {
        String sql = "SELECT a.id, a.ticker, a.board, a.name, a.asset_type "
                + "FROM assets a JOIN positions p ON p.asset_id = a.id "
                + "WHERE p.user_id = ? ORDER BY a.ticker, a.board";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> new Asset(result.getLong("id"), result.getString("ticker"),
                    result.getString("board"), result.getString("name"), result.getString("asset_type")), userId);
        }
    }

    public List<Asset> getAvailableAssets() throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection, "SELECT id, ticker, board, name, asset_type FROM assets ORDER BY ticker, board",
                    result -> new Asset(result.getLong("id"), result.getString("ticker"), result.getString("board"),
                            result.getString("name"), result.getString("asset_type")));
        }
    }

    public boolean assetExists(long assetId) throws SQLException {
        try (Connection connection = database.connect()) {
            return !crud.select(connection, "SELECT 1 FROM assets WHERE id = ?", result -> 1, assetId).isEmpty();
        }
    }

    public void addPosition(long userId, long assetId, BigDecimal quantity, BigDecimal purchasePrice) throws SQLException {
        try (Connection connection = database.connect()) {
            addPosition(connection, userId, assetId, quantity, purchasePrice);
        }
    }

    private void addPosition(Connection connection, long userId, long assetId, BigDecimal quantity,
                             BigDecimal purchasePrice) throws SQLException {
        // Compute the weighted average before changing the previous quantity.
        String sql = """
                INSERT INTO positions(user_id, asset_id, quantity, average_purchase_price) VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    average_purchase_price = ROUND(
                        CAST(quantity * average_purchase_price + VALUES(quantity) * VALUES(average_purchase_price)
                            AS DECIMAL(65, 30)) / (quantity + VALUES(quantity)), 4),
                    quantity = quantity + VALUES(quantity)
                """;
        try {
            crud.update(connection, sql, userId, assetId, quantity, purchasePrice);
        } catch (SQLException exception) {
            if (exception.getErrorCode() == MYSQL_VALUE_OUT_OF_RANGE) {
                throw new IllegalArgumentException("Итоговое количество превышает допустимый предел", exception);
            }
            throw exception;
        }
    }

    public int updatePosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice) throws SQLException {
        String sql = "UPDATE positions SET quantity = ?, average_purchase_price = ? WHERE user_id = ? AND asset_id = ?";
        try (Connection connection = database.connect()) {
            return crud.update(connection, sql, quantity, averagePrice, userId, assetId);
        }
    }

    public int deletePosition(long userId, long assetId) throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.delete(connection, "DELETE FROM positions WHERE user_id = ? AND asset_id = ?", userId, assetId);
        }
    }

    public void saveQuote(long assetId, LocalDateTime quotedAt, BigDecimal price) throws SQLException {
        String sql = "INSERT INTO quotes(asset_id, quoted_at, price) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE price = VALUES(price)";
        try (Connection connection = database.connect()) {
            crud.update(connection, sql, assetId, quotedAt, price);
        }
    }

    public List<PositionData> getPositions(long userId) throws SQLException {
        String sql = "SELECT p.asset_id, a.ticker, p.quantity, p.average_purchase_price, q.price, q.quoted_at "
                + "FROM positions p JOIN assets a ON a.id = p.asset_id "
                + "LEFT JOIN quotes q ON q.id = (SELECT q2.id FROM quotes q2 "
                + "WHERE q2.asset_id = p.asset_id ORDER BY q2.quoted_at DESC LIMIT 1) "
                + "WHERE p.user_id = ? ORDER BY a.ticker";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> {
                var data = new PositionData(result.getLong("asset_id"), result.getString("ticker"),
                        result.getBigDecimal("quantity"), result.getBigDecimal("average_purchase_price"), result.getBigDecimal("price"));
                var timestamp = result.getTimestamp("quoted_at");
                data.setQuotedAt(timestamp == null ? null : timestamp.toLocalDateTime());
                return data;
            }, userId);
        }
    }
}
