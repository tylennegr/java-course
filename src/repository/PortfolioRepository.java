package repository;

import db.CRUD;
import db.Database;
import model.Asset;
import model.MarketQuote;
import model.PositionData;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class PortfolioRepository {
    private static final int MYSQL_VALUE_OUT_OF_RANGE = 1264;
    private final Database database = new Database();
    private final CRUD crud = new CRUD();

    public void addPosition(long userId, Asset asset, BigDecimal quantity, BigDecimal purchasePrice,
                            MarketQuote quote) throws SQLException {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                long assetId = asset.getId();
                if (assetId == 0) {
                    assetId = crud.insert(connection, "INSERT INTO assets(ticker, board, name, asset_type) VALUES (?, ?, ?, ?) "
                                    + "ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)",
                            asset.getTicker(), asset.getBoard(), asset.getName(), asset.getType());
                }
                if (quote != null) {
                    saveQuote(connection, assetId, quote.quotedAt(), quote.price());
                }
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
                + "WHERE p.user_id = ? AND EXISTS (SELECT 1 FROM quotes q WHERE q.asset_id = a.id AND q.price > 0) "
                + "ORDER BY a.ticker, a.board";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, this::readAsset, userId);
        }
    }

    public List<Asset> getAvailableAssets() throws SQLException {
        try (Connection connection = database.connect()) {
            return crud.select(connection, "SELECT id, ticker, board, name, asset_type FROM assets ORDER BY ticker, board",
                    this::readAsset);
        }
    }

    public Optional<Asset> findAsset(long assetId) throws SQLException {
        String sql = "SELECT id, ticker, board, name, asset_type FROM assets WHERE id = ?";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, this::readAsset, assetId).stream().findFirst();
        }
    }

    private Asset readAsset(ResultSet result) throws SQLException {
        return new Asset(result.getLong("id"), result.getString("ticker"), result.getString("board"),
                result.getString("name"), result.getString("asset_type"));
    }

    public boolean hasQuote(Asset asset) throws SQLException {
        String sql = "SELECT 1 FROM quotes q JOIN assets a ON a.id = q.asset_id "
                + "WHERE a.ticker = ? AND a.board = ? AND q.price > 0 LIMIT 1";
        try (Connection connection = database.connect()) {
            return !crud.select(connection, sql, result -> 1, asset.getTicker(), asset.getBoard()).isEmpty();
        }
    }

    private void addPosition(Connection connection, long userId, long assetId, BigDecimal quantity,
                             BigDecimal purchasePrice) throws SQLException {
        // Compute the weighted average before changing the previous quantity.
        String sql = """
                INSERT INTO positions(user_id, asset_id, quantity, average_purchase_price)
                SELECT ?, ?, ?, ? FROM DUAL WHERE EXISTS (SELECT 1 FROM quotes WHERE asset_id = ? AND price > 0)
                ON DUPLICATE KEY UPDATE
                    average_purchase_price = ROUND(
                        CAST(quantity * average_purchase_price + VALUES(quantity) * VALUES(average_purchase_price)
                            AS DECIMAL(65, 30)) / (quantity + VALUES(quantity)), 4),
                    quantity = quantity + VALUES(quantity)
                """;
        try {
            if (crud.update(connection, sql, userId, assetId, quantity, purchasePrice, assetId) == 0) {
                throw new IllegalArgumentException("Для добавления позиции нужна рублёвая котировка MOEX");
            }
        } catch (SQLException exception) {
            if (exception.getErrorCode() == MYSQL_VALUE_OUT_OF_RANGE) {
                throw new IllegalArgumentException("Итоговое количество превышает допустимый предел", exception);
            }
            throw exception;
        }
    }

    public int updatePosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice) throws SQLException {
        String sql = "UPDATE positions SET quantity = ?, average_purchase_price = ? WHERE user_id = ? AND asset_id = ? "
                + "AND EXISTS (SELECT 1 FROM quotes WHERE quotes.asset_id = positions.asset_id AND price > 0)";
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
        try (Connection connection = database.connect()) {
            saveQuote(connection, assetId, quotedAt, price);
        }
    }

    private void saveQuote(Connection connection, long assetId, LocalDateTime quotedAt, BigDecimal price)
            throws SQLException {
        crud.update(connection, "INSERT INTO quotes(asset_id, quoted_at, price) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE price = VALUES(price)", assetId, quotedAt, price);
    }

    public List<PositionData> getPositions(long userId) throws SQLException {
        String sql = "SELECT p.asset_id, a.ticker, p.quantity, p.average_purchase_price, q.price, q.quoted_at "
                + "FROM positions p JOIN assets a ON a.id = p.asset_id "
                + "JOIN quotes q ON q.id = (SELECT q2.id FROM quotes q2 "
                + "WHERE q2.asset_id = p.asset_id AND q2.price > 0 ORDER BY q2.quoted_at DESC LIMIT 1) "
                + "WHERE p.user_id = ? ORDER BY a.ticker";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> {
                var data = new PositionData(result.getLong("asset_id"), result.getString("ticker"),
                        result.getBigDecimal("quantity"), result.getBigDecimal("average_purchase_price"), result.getBigDecimal("price"));
                data.setQuotedAt(result.getTimestamp("quoted_at").toLocalDateTime());
                return data;
            }, userId);
        }
    }
}
