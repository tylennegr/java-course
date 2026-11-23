package investments;

import model.Asset;
import model.MarketQuote;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class MoexClient {
    private static final String STOCK_MARKETS = "https://iss.moex.com/iss/engines/stock/markets/";
    private static final Duration CATALOG_TTL = Duration.ofMinutes(15);
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Map<Board, Catalog> catalogs = new ConcurrentHashMap<>();

    public enum Board {
        TQBR("shares", "Акции, депозитарные расписки и фонды"),
        TQOB("bonds", "Государственные облигации"),
        TQCB("bonds", "Облигации с расчётами в рублях"),
        TQOD("bonds", "Облигации с расчётами в долларах США"),
        TQOE("bonds", "Облигации с расчётами в евро"),
        TQOY("bonds", "Облигации с расчётами в юанях");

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
        HttpRequest request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(15)).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw new IOException("MOEX ISS returned HTTP " + response.statusCode());
        }
        List<Instrument> instruments = parseInstruments(response.body(), board);
        catalogs.put(board, new Catalog(instruments, Instant.now().plus(CATALOG_TTL)));
        return instruments;
    }

    private List<Instrument> parseInstruments(String xml, Board board) throws IOException {
        Document document;
        try {
            document = readDocument(xml);
        } catch (Exception exception) {
            throw new IOException("Invalid MOEX ISS catalog", exception);
        }
        Element securities = (Element) document.getElementsByTagName("data").item(0);
        if (securities == null || !"securities".equals(securities.getAttribute("id"))) {
            throw new IOException("MOEX ISS catalog is missing the securities table");
        }
        List<Instrument> instruments = new ArrayList<>();
        var rows = securities.getElementsByTagName("row");
        for (int index = 0; index < rows.getLength(); index++) {
            Element row = (Element) rows.item(index);
            String type = board == Board.TQBR ? switch (row.getAttribute("SECTYPE")) {
                case "1", "2", "D" -> "STOCK";
                case "9", "A", "B", "E", "J" -> "FUND";
                default -> null;
            } : "BOND";
            String ticker = row.getAttribute("SECID");
            String shortName = row.getAttribute("SHORTNAME");
            String name = row.getAttribute("SECNAME");
            if (type != null && board.name().equals(row.getAttribute("BOARDID")) && !ticker.isBlank()) {
                instruments.add(new Instrument(ticker, name.isBlank() ? shortName : name, shortName,
                        row.getAttribute("ISIN"), type));
            }
        }
        return List.copyOf(instruments);
    }

    public Result fetch(List<Asset> assets) {
        var groups = assets.stream().collect(Collectors.groupingBy(asset -> market(asset) + "/" + asset.getBoard()));
        List<CompletableFuture<Result>> requests = new ArrayList<>();
        for (List<Asset> group : groups.values()) {
            for (int start = 0; start < group.size(); start += 10) {
                List<Asset> batch = List.copyOf(group.subList(start, Math.min(start + 10, group.size())));
                HttpRequest request = HttpRequest.newBuilder(url(batch)).timeout(Duration.ofSeconds(5))
                        .header("Accept", "application/xml").GET().build();
                requests.add(client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                        .orTimeout(6, TimeUnit.SECONDS).handle((response, failure) -> {
                            if (failure != null || response.statusCode() != 200) {
                                return unavailable(batch);
                            }
                            try {
                                return parse(response.body(), batch);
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
                + ": MOEX не ответил корректно. Сохранённая цена оставлена без изменений.").toList());
    }

    private Document readDocument(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private Result parse(String xml, List<Asset> assets) throws Exception {
        var document = readDocument(xml);
        Map<String, Element> securities = new HashMap<>();
        Map<String, Element> marketdata = new HashMap<>();
        var blocks = document.getElementsByTagName("data");
        for (int index = 0; index < blocks.getLength(); index++) {
            Element block = (Element) blocks.item(index);
            Map<String, Element> destination = switch (block.getAttribute("id")) {
                case "securities" -> securities;
                case "marketdata" -> marketdata;
                default -> null;
            };
            if (destination == null) {
                continue;
            }
            var rows = block.getElementsByTagName("row");
            for (int rowIndex = 0; rowIndex < rows.getLength(); rowIndex++) {
                Element row = (Element) rows.item(rowIndex);
                destination.put(row.getAttribute("SECID") + "/" + row.getAttribute("BOARDID"), row);
            }
        }
        Map<Long, MarketQuote> quotes = new HashMap<>();
        List<String> messages = new ArrayList<>();
        for (Asset asset : assets) {
            try {
                String key = asset.getTicker() + "/" + asset.getBoard();
                Element security = securities.get(key);
                Element data = marketdata.get(key);
                if (security == null || !rubles(security.getAttribute("CURRENCYID"))
                        || ("BOND".equals(asset.getType()) && !rubles(security.getAttribute("FACEUNIT")))) {
                    throw new IllegalArgumentException();
                }
                BigDecimal price = data == null ? null : positive(data.getAttribute("LAST"));
                LocalDateTime quotedAt;
                if (price != null) {
                    LocalDateTime systemTime = LocalDateTime.parse(data.getAttribute("SYSTIME").replace(' ', 'T'));
                    quotedAt = systemTime.toLocalDate().atTime(LocalTime.parse(data.getAttribute("TIME")));
                    if (quotedAt.isAfter(systemTime)) {
                        quotedAt = quotedAt.minusDays(1);
                    }
                } else {
                    price = positive(security.getAttribute("PREVPRICE"));
                    quotedAt = LocalDate.parse(security.getAttribute("PREVDATE")).atStartOfDay();
                    if (price == null) {
                        throw new IllegalArgumentException();
                    }
                }
                if ("BOND".equals(asset.getType())) {
                    BigDecimal faceValue = positive(security.getAttribute("FACEVALUE"));
                    if (faceValue == null) {
                        throw new IllegalArgumentException();
                    }
                    price = price.multiply(faceValue).movePointLeft(2);
                }
                price = price.setScale(4, RoundingMode.HALF_UP);
                if (price.signum() <= 0 || price.precision() - price.scale() > 14) {
                    throw new IllegalArgumentException();
                }
                quotes.put(asset.getId(), new MarketQuote(price, quotedAt));
            } catch (RuntimeException exception) {
                messages.add(label(asset) + ": подходящей рублёвой котировки нет. Проверьте тикер и режим торгов; сохранённая цена оставлена.");
            }
        }
        return new Result(quotes, messages);
    }

    private BigDecimal positive(String value) {
        if (value.isBlank()) {
            return null;
        }
        BigDecimal number = new BigDecimal(value);
        return number.signum() > 0 ? number : null;
    }

    private boolean rubles(String currency) {
        return "SUR".equals(currency) || "RUB".equals(currency);
    }

    private String label(Asset asset) {
        return asset.getTicker() + " (" + asset.getBoard() + ")";
    }
}
