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
import java.util.Locale;

public final class PortfolioService {
    private final PortfolioRepository repository = new PortfolioRepository();

    public long addAsset(String ticker, String board, String name, String type) throws SQLException {
        if (ticker == null || ticker.isBlank() || board == null || board.isBlank()
                || name == null || name.isBlank() || ticker.trim().length() > 30
                || board.trim().length() > 20 || name.trim().length() > 255) {
            throw new IllegalArgumentException("Укажите тикер (до 30 символов), режим торгов (до 20) и название актива (до 255)");
        }
        if (!"STOCK".equals(type) && !"BOND".equals(type) && !"FUND".equals(type)) {
            throw new IllegalArgumentException("Тип актива должен быть STOCK, BOND или FUND");
        }
        return repository.addAsset(ticker.trim().toUpperCase(Locale.ROOT), board.trim().toUpperCase(Locale.ROOT), name.trim(), type);
    }

    public List<Asset> getAssets(long userId) throws SQLException {
        return repository.getAssets(userId);
    }

    public List<Asset> getAvailableAssets() throws SQLException {
        return repository.getAvailableAssets();
    }

    public void setPosition(long userId, long assetId, BigDecimal quantity, BigDecimal averagePrice)
            throws SQLException {
        if (!fitsDecimal(quantity, 12, 6) || quantity.signum() <= 0
                || !fitsDecimal(averagePrice, 14, 4) || averagePrice.signum() < 0) {
            throw new IllegalArgumentException("Количество: положительное, до 12 цифр и 6 дробных знаков; цена: неотрицательная, до 14 цифр и 4 дробных знаков");
        }
        if (!repository.assetExists(assetId)) {
            throw new IllegalArgumentException("Актив не найден");
        }
        repository.setPosition(userId, assetId, quantity, averagePrice);
    }

    public void deletePosition(long userId, long assetId) throws SQLException {
        if (repository.deletePosition(userId, assetId) == 0) {
            throw new IllegalArgumentException("Позиция не найдена");
        }
    }

    public void saveQuote(long assetId, LocalDateTime quotedAt, BigDecimal price) throws SQLException {
        if (quotedAt == null || quotedAt.getYear() < 1000 || quotedAt.getYear() > 9999
                || !fitsDecimal(price, 14, 4) || price.signum() <= 0) {
            throw new IllegalArgumentException("Укажите время (1000–9999 годы) и положительную цену: до 14 цифр и 4 дробных знаков");
        }
        repository.saveQuote(assetId, quotedAt, price);
    }

    public void saveQuote(long userId, long assetId, LocalDateTime quotedAt, BigDecimal price) throws SQLException {
        if (!repository.ownsPosition(userId, assetId)) {
            throw new IllegalArgumentException("Добавьте актив в свой портфель перед сохранением котировки");
        }
        saveQuote(assetId, quotedAt, price);
    }

    private boolean fitsDecimal(BigDecimal value, int integerDigits, int fractionDigits) {
        return value != null && value.precision() - value.scale() <= integerDigits
                && value.stripTrailingZeros().scale() <= fractionDigits;
    }

    public List<Position> getPositions(long userId) throws SQLException {
        List<Position> positions = new ArrayList<>();
        for (PositionData data : repository.getPositions(userId)) {
            BigDecimal invested = data.getQuantity().multiply(data.getAveragePrice());
            BigDecimal current = data.getPrice() == null ? null : data.getQuantity().multiply(data.getPrice());
            BigDecimal profit = current == null ? null : current.subtract(invested);
            var position = new Position(data.getAssetId(), data.getTicker(), data.getQuantity(),
                    data.getAveragePrice(), data.getPrice(), invested, current, profit);
            position.setQuotedAt(data.getQuotedAt());
            positions.add(position);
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
