package service;

import db.CRUD;
import db.Database;
import model.Asset;
import model.PortfolioSummary;
import model.Position;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public final class PortfolioService {
    private final Database database;
    private final CRUD crud;

    public PortfolioService() {
        this.database = new Database();
        this.crud = new CRUD();
    }

    public long addAsset(String ticker, String board, String name, String type) throws SQLException {
        if (ticker == null || ticker.isBlank() || board == null || board.isBlank()
                || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Укажите код, режим торгов и название актива");
        }
        if (!"STOCK".equals(type) && !"BOND".equals(type) && !"FUND".equals(type)) {
            throw new IllegalArgumentException("Тип актива должен быть STOCK, BOND или FUND");
        }
        try (Connection connection = database.connect()) {
            return crud.insert(connection, "INSERT INTO assets(ticker, board, name, asset_type) VALUES (?, ?, ?, ?)",
                    ticker.trim().toUpperCase(), board.trim().toUpperCase(), name.trim(), type);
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

    public void setPosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice)
            throws SQLException {
        if (quantity == null || quantity.signum() <= 0 || averagePrice == null || averagePrice.signum() < 0) {
            throw new IllegalArgumentException("Количество должно быть положительным, цена неотрицательной");
        }
        String sql = "INSERT INTO positions(user_id, asset_id, quantity, average_purchase_price) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE quantity = VALUES(quantity), average_purchase_price = VALUES(average_purchase_price)";
        try (Connection connection = database.connect()) {
            crud.update(connection, sql, userId, assetId, quantity, averagePrice);
        }
    }

    public void deletePosition(long userId, long assetId) throws SQLException {
        try (Connection connection = database.connect()) {
            if (crud.delete(connection, "DELETE FROM positions WHERE user_id = ? AND asset_id = ?",
                    userId, assetId) == 0) {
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
        try (Connection connection = database.connect()) {
            crud.update(connection, sql, assetId, quotedAt, price);
        }
    }

    public List<Position> getPositions(long userId) throws SQLException {
        String sql = "SELECT p.asset_id, a.ticker, p.quantity, p.average_purchase_price, q.price "
                + "FROM positions p JOIN assets a ON a.id = p.asset_id "
                + "LEFT JOIN quotes q ON q.id = (SELECT q2.id FROM quotes q2 "
                + "WHERE q2.asset_id = p.asset_id ORDER BY q2.quoted_at DESC LIMIT 1) "
                + "WHERE p.user_id = ? ORDER BY a.ticker";
        try (Connection connection = database.connect()) {
            return crud.select(connection, sql, result -> {
                BigDecimal quantity = result.getBigDecimal("quantity");
                BigDecimal average = result.getBigDecimal("average_purchase_price");
                BigDecimal price = result.getBigDecimal("price");
                BigDecimal invested = quantity.multiply(average);
                BigDecimal current = price == null ? null : quantity.multiply(price);
                BigDecimal profit = current == null ? null : current.subtract(invested);
                return new Position(result.getLong("asset_id"), result.getString("ticker"), quantity,
                        average, price, invested, current, profit);
            }, userId);
        }
    }

    public PortfolioSummary getSummary(long userId) throws SQLException {
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal pricedInvested = BigDecimal.ZERO;
        BigDecimal current = BigDecimal.ZERO;
        int withoutQuote = 0;
        for (Position position : getPositions(userId)) {
            invested = invested.add(position.getInvested());
            if (position.getCurrentValue() == null) {
                withoutQuote++;
            } else {
                pricedInvested = pricedInvested.add(position.getInvested());
                current = current.add(position.getCurrentValue());
            }
        }
        return new PortfolioSummary(invested, pricedInvested, current,
                current.subtract(pricedInvested), withoutQuote);
    }
}
