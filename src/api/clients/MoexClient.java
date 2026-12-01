package api.clients;

import api.ApiClient;
import model.Asset;
import model.MarketQuote;
import utils.parsers.MoexXmlParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class MoexClient extends ApiClient {
    private static final String STOCK_MARKETS = "https://iss.moex.com/iss/engines/stock/markets/";
    private static final Duration CATALOG_TTL = Duration.ofMinutes(15);
    private final MoexXmlParser parser = new MoexXmlParser();
    private final Map<Board, Catalog> catalogs = new ConcurrentHashMap<>();

    public enum Board {
        TQBR("shares", "Акции, депозитарные расписки и фонды"),
        TQOB("bonds", "Государственные облигации"),
        TQCB("bonds", "Облигации с расчётами в рублях");

        private final String market;
        private final String label;

        Board(String market, String label) {
            this.market = market;
            this.label = label;
        }

        public String getLabel() { return label; }
    }

    public record Instrument(String ticker, String name, String shortName, String isin, String type) {}

    private record Catalog(List<Instrument> instruments, Instant expires) {}

    public record Result(Map<Long, MarketQuote> quotes, List<String> messages) {
    }

    public List<Instrument> instruments(Board board) throws IOException, InterruptedException {
        Catalog cached = catalogs.get(board);
        if (cached != null && cached.expires().isAfter(Instant.now())) {
            return cached.instruments();
        }
        URI url = URI.create(STOCK_MARKETS + board.market + "/boards/" + board.name()
                + "/securities.xml?iss.meta=off&iss.only=securities"
                + "&securities.columns=SECID,BOARDID,SECNAME,SHORTNAME,ISIN,SECTYPE");
        var response = get(url, Duration.ofSeconds(15), Map.of());
        if (response.statusCode() != 200) {
            throw new IOException("MOEX ISS returned HTTP " + response.statusCode());
        }
        List<Instrument> instruments = parser.parseInstruments(response.body(), board);
        catalogs.put(board, new Catalog(instruments, Instant.now().plus(CATALOG_TTL)));
        return instruments;
    }

    public Result fetch(List<Asset> assets) {
        var groups = assets.stream().collect(Collectors.groupingBy(asset -> market(asset) + "/" + asset.getBoard()));
        List<CompletableFuture<Result>> requests = new ArrayList<>();
        for (List<Asset> group : groups.values()) {
            for (int start = 0; start < group.size(); start += 10) {
                List<Asset> batch = List.copyOf(group.subList(start, Math.min(start + 10, group.size())));
                requests.add(getAsync(url(batch), Duration.ofSeconds(5), Map.of("Accept", "application/xml"))
                        .orTimeout(6, TimeUnit.SECONDS).handle((response, failure) -> {
                            if (failure != null || response.statusCode() != 200) {
                                return unavailable(batch);
                            }
                            try {
                                return parser.parseQuotes(response.body(), batch);
                            } catch (Exception exception) {
                                return unavailable(batch);
                            }
                        }));
            }
        }
        Map<Long, MarketQuote> quotes = new HashMap<>();
        List<String> messages = new ArrayList<>();
        for (CompletableFuture<Result> request : requests) {
            Result result = request.join();
            quotes.putAll(result.quotes());
            messages.addAll(result.messages());
        }
        return new Result(quotes, messages);
    }

    private URI url(List<Asset> batch) {
        Asset first = batch.getFirst();
        String tickers = batch.stream().map(Asset::getTicker).collect(Collectors.joining(","));
        return URI.create(STOCK_MARKETS + market(first)
                + "/boards/" + encode(first.getBoard()) + "/securities.xml?iss.meta=off&iss.only=securities,marketdata"
                + "&securities=" + encode(tickers)
                + "&securities.columns=SECID,BOARDID,PREVPRICE,PREVDATE,CURRENCYID,FACEVALUE,FACEUNIT"
                + "&marketdata.columns=SECID,BOARDID,LAST,SYSTIME,TIME");
    }

    private String market(Asset asset) {
        return "BOND".equals(asset.getType()) ? "bonds" : "shares";
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private Result unavailable(List<Asset> assets) {
        return new Result(Map.of(), assets.stream().map(asset -> label(asset)
                + ": не удалось получить котировку MOEX.").toList());
    }

    private String label(Asset asset) {
        return asset.getTicker() + " (" + asset.getBoard() + ")";
    }
}
