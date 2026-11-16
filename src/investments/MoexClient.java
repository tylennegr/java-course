package investments;

import model.Asset;
import model.MarketQuote;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class MoexClient {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public record Result(Map<Long, MarketQuote> quotes, List<String> messages) {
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
        return URI.create("https://iss.moex.com/iss/engines/stock/markets/" + market(first)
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

    private Result parse(String xml, List<Asset> assets) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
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
