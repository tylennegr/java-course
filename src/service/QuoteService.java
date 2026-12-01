package service;

import api.clients.MoexClient;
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
        var quote = moex.fetchQuotes(List.of(asset)).getQuotes().get(asset.getId());
        if (quote == null) {
            throw new IllegalArgumentException("Для добавления " + asset.getTicker() + " нужна доступная рублёвая котировка MOEX");
        }
        return quote;
    }

    public QuoteRefresh refresh(long userId) throws SQLException {
        var result = moex.fetchQuotes(repository.getAssets(userId));
        for (var entry : result.getQuotes().entrySet()) {
            repository.saveQuote(entry.getKey(), entry.getValue().getQuotedAt(), entry.getValue().getPrice());
        }
        return new QuoteRefresh(result.getQuotes().size(), LocalDateTime.now(ZoneId.of("Europe/Moscow")), result.getMessages());
    }
}
