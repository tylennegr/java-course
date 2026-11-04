package service;

import model.Asset;
import model.PortfolioSummary;
import model.Position;
import model.PositionData;
import repository.PortfolioRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PortfolioService {
    private final PortfolioRepository repository = new PortfolioRepository();

    public long addAsset(String ticker, String board, String name, String type) throws SQLException {
        if (ticker == null || ticker.isBlank() || board == null || board.isBlank()
                || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Укажите код, режим торгов и название актива");
        }
        if (!"STOCK".equals(type) && !"BOND".equals(type) && !"FUND".equals(type)) {
            throw new IllegalArgumentException("Тип актива должен быть STOCK, BOND или FUND");
        }
        return repository.addAsset(ticker.trim().toUpperCase(), board.trim().toUpperCase(), name.trim(), type);
    }

    public List<Asset> getAssets(long userId) throws SQLException {
        return repository.getAssets(userId);
    }

    public void setPosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice)
            throws SQLException {
        if (quantity == null || quantity.signum() <= 0 || averagePrice == null || averagePrice.signum() < 0) {
            throw new IllegalArgumentException("Количество должно быть положительным, цена неотрицательной");
        }
        repository.setPosition(userId, assetId, quantity, averagePrice);
    }

    public void deletePosition(long userId, long assetId) throws SQLException {
        if (repository.deletePosition(userId, assetId) == 0) {
            throw new IllegalArgumentException("Позиция не найдена");
        }
    }

    public void saveQuote(long assetId, LocalDateTime quotedAt, BigDecimal price) throws SQLException {
        if (quotedAt == null || price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Укажите время и положительную цену");
        }
        repository.saveQuote(assetId, quotedAt, price);
    }

    public List<Position> getPositions(long userId) throws SQLException {
        List<Position> positions = new ArrayList<>();
        for (PositionData data : repository.getPositions(userId)) {
            BigDecimal invested = data.getQuantity().multiply(data.getAveragePrice());
            BigDecimal current = data.getPrice() == null ? null : data.getQuantity().multiply(data.getPrice());
            BigDecimal profit = current == null ? null : current.subtract(invested);
            positions.add(new Position(data.getAssetId(), data.getTicker(), data.getQuantity(),
                    data.getAveragePrice(), data.getPrice(), invested, current, profit));
        }
        return positions;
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
