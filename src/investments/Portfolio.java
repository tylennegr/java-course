package investments;

import db.Database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class Portfolio {
    private final Database database;

    public Portfolio(Database database) {
        this.database = database;
    }

    public record Asset(long id, String ticker, String board, String name, String type) {
    }

    public record Position(long assetId, String ticker, BigDecimal quantity, BigDecimal averagePrice,
                           BigDecimal latestPrice, BigDecimal invested, BigDecimal currentValue,
                           BigDecimal profit) {
    }

    public record Summary(BigDecimal invested, BigDecimal pricedInvested, BigDecimal currentValue,
                          BigDecimal profit, int withoutQuote) {
    }

    public long addAsset(String ticker, String board, String name, String type) throws SQLException {
        if (ticker == null || ticker.isBlank() || board == null || board.isBlank()
                || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Укажите код, режим торгов и название актива");
        }
        if (!"STOCK".equals(type) && !"BOND".equals(type) && !"FUND".equals(type)) {
            throw new IllegalArgumentException("Тип актива должен быть STOCK, BOND или FUND");
        }
        String sql = "INSERT INTO assets(ticker, board, name, asset_type) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, ticker.trim().toUpperCase());
            statement.setString(2, board.trim().toUpperCase());
            statement.setString(3, name.trim());
            statement.setString(4, type);
            statement.executeUpdate();
            return database.generatedId(statement);
        }
    }

    public List<Asset> assets(long userId) throws SQLException {
        String sql = "SELECT a.id, a.ticker, a.board, a.name, a.asset_type "
                + "FROM assets a JOIN positions p ON p.asset_id = a.id "
                + "WHERE p.user_id = ? ORDER BY a.ticker, a.board";
        List<Asset> assets = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    assets.add(new Asset(result.getLong("id"), result.getString("ticker"),
                            result.getString("board"), result.getString("name"), result.getString("asset_type")));
                }
            }
        }
        return assets;
    }

    public void setPosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice)
            throws SQLException {
        if (quantity == null || quantity.signum() <= 0 || averagePrice == null || averagePrice.signum() < 0) {
            throw new IllegalArgumentException("Количество должно быть положительным, цена неотрицательной");
        }
        String sql = "INSERT INTO positions(user_id, asset_id, quantity, average_purchase_price) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE quantity = VALUES(quantity), average_purchase_price = VALUES(average_purchase_price)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, assetId);
            statement.setBigDecimal(3, quantity);
            statement.setBigDecimal(4, averagePrice);
            statement.executeUpdate();
        }
    }

    public void deletePosition(long userId, long assetId) throws SQLException {
        String sql = "DELETE FROM positions WHERE user_id = ? AND asset_id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, assetId);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Позиция не найдена");
            }
        }
    }

    public void saveQuote(long assetId, LocalDateTime quotedAt, BigDecimal price) throws SQLException {
        if (quotedAt == null || price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Укажите время и положительную цену");
        }
        String sql = "INSERT INTO quotes(asset_id, quoted_at, price) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE price = VALUES(price)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, assetId);
            statement.setTimestamp(2, Timestamp.valueOf(quotedAt));
            statement.setBigDecimal(3, price);
            statement.executeUpdate();
        }
    }

    public List<Position> positions(long userId) throws SQLException {
        String sql = "SELECT p.asset_id, a.ticker, p.quantity, p.average_purchase_price, q.price "
                + "FROM positions p JOIN assets a ON a.id = p.asset_id "
                + "LEFT JOIN quotes q ON q.id = (SELECT q2.id FROM quotes q2 "
                + "WHERE q2.asset_id = p.asset_id ORDER BY q2.quoted_at DESC LIMIT 1) "
                + "WHERE p.user_id = ? ORDER BY a.ticker";
        List<Position> positions = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    BigDecimal quantity = result.getBigDecimal("quantity");
                    BigDecimal average = result.getBigDecimal("average_purchase_price");
                    BigDecimal price = result.getBigDecimal("price");
                    BigDecimal invested = quantity.multiply(average);
                    BigDecimal current = price == null ? null : quantity.multiply(price);
                    BigDecimal profit = current == null ? null : current.subtract(invested);
                    positions.add(new Position(result.getLong("asset_id"), result.getString("ticker"),
                            quantity, average, price, invested, current, profit));
                }
            }
        }
        return positions;
    }

    public Summary summary(long userId) throws SQLException {
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal pricedInvested = BigDecimal.ZERO;
        BigDecimal current = BigDecimal.ZERO;
        int withoutQuote = 0;
        for (Position position : positions(userId)) {
            invested = invested.add(position.invested());
            if (position.currentValue() == null) {
                withoutQuote++;
            } else {
                pricedInvested = pricedInvested.add(position.invested());
                current = current.add(position.currentValue());
            }
        }
        return new Summary(invested, pricedInvested, current, current.subtract(pricedInvested), withoutQuote);
    }
}
