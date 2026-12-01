package utils.parsers;

import api.clients.MoexClient.Board;
import api.clients.MoexClient.Instrument;
import api.clients.MoexClient.Result;
import model.Asset;
import model.MarketQuote;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MoexXmlParser {
    public List<Instrument> parseInstruments(String xml, Board board) throws IOException {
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

    private Document readDocument(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    public Result parseQuotes(String xml, List<Asset> assets) throws Exception {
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
                messages.add(label(asset) + ": MOEX не вернула подходящую рублёвую котировку.");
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
