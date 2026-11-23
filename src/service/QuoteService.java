package service;

import investments.MoexClient;
import model.Asset;
import model.MarketQuote;
import model.QuoteRefresh;
import repository.PortfolioRepository;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public final class QuoteService {
    private final PortfolioRepository repository = new PortfolioRepository();
    private final MoexClient moex = new MoexClient();

    public MarketQuote fetchInitialQuote(Asset asset) throws SQLException {
        if (repository.hasQuote(asset)) {
            return null;
        }
        var quote = moex.fetch(List.of(asset)).quotes().get(asset.getId());
        if (quote == null) {
            throw new IllegalArgumentException("Для добавления " + asset.getTicker() + " нужна доступная рублёвая котировка MOEX");
        }
        return quote;
    }

    public QuoteRefresh refresh(long userId) throws SQLException {
        var result = moex.fetch(repository.getAssets(userId));
        for (var entry : result.quotes().entrySet()) {
            repository.saveQuote(entry.getKey(), entry.getValue().quotedAt(), entry.getValue().price());
        }
        return new QuoteRefresh(result.quotes().size(), LocalDateTime.now(ZoneId.of("Europe/Moscow")), result.messages());
    }
}
