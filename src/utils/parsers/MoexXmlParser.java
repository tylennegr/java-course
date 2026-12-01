package utils.parsers;

import api.clients.MoexClient.Board;
import model.MoexInstrument;
import model.MoexResult;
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
    public List<MoexInstrument> parseInstruments(String xml, Board board) throws IOException {
        Element securities = readInstrumentTable(xml);
        List<MoexInstrument> instruments = new ArrayList<>();
        var rows = securities.getElementsByTagName("row");
        for (int index = 0; index < rows.getLength(); index++) {
            MoexInstrument instrument = parseInstrument((Element) rows.item(index), board);
            if (instrument != null) {
                instruments.add(instrument);
            }
        }
        return List.copyOf(instruments);
    }

    private Element readInstrumentTable(String xml) throws IOException {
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
        return securities;
    }

    private MoexInstrument parseInstrument(Element row, Board board) {
        String type = instrumentType(row, board);
        String ticker = row.getAttribute("SECID");
        if (type == null || !board.name().equals(row.getAttribute("BOARDID")) || ticker.isBlank()) {
            return null;
        }
        String shortName = row.getAttribute("SHORTNAME");
        String name = row.getAttribute("SECNAME");
        return new MoexInstrument(ticker, name.isBlank() ? shortName : name, shortName,
                row.getAttribute("ISIN"), type);
    }

    private String instrumentType(Element row, Board board) {
        return board == Board.TQBR ? switch (row.getAttribute("SECTYPE")) {
            case "1", "2", "D" -> "STOCK";
            case "9", "A", "B", "E", "J" -> "FUND";
            default -> null;
        } : "BOND";
    }

    private Document readDocument(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    public MoexResult parseQuotes(String xml, List<Asset> assets) throws Exception {
        var document = readDocument(xml);
        Map<String, Element> securities = readRows(document, "securities");
        Map<String, Element> marketdata = readRows(document, "marketdata");
        Map<Long, MarketQuote> quotes = new HashMap<>();
        List<String> messages = new ArrayList<>();
        for (Asset asset : assets) {
            try {
                String key = asset.getTicker() + "/" + asset.getBoard();
                quotes.put(asset.getId(), parseQuote(asset, securities.get(key), marketdata.get(key)));
            } catch (RuntimeException exception) {
                messages.add(label(asset) + ": MOEX не вернула подходящую рублёвую котировку.");
            }
        }
        return new MoexResult(quotes, messages);
    }

    private Map<String, Element> readRows(Document document, String table) {
        Map<String, Element> result = new HashMap<>();
        var blocks = document.getElementsByTagName("data");
        for (int index = 0; index < blocks.getLength(); index++) {
            Element block = (Element) blocks.item(index);
            if (!table.equals(block.getAttribute("id"))) {
                continue;
            }
            var rows = block.getElementsByTagName("row");
            for (int rowIndex = 0; rowIndex < rows.getLength(); rowIndex++) {
                Element row = (Element) rows.item(rowIndex);
                result.put(row.getAttribute("SECID") + "/" + row.getAttribute("BOARDID"), row);
            }
        }
        return result;
    }

    private MarketQuote parseQuote(Asset asset, Element security, Element data) {
        if (security == null || !rubles(security.getAttribute("CURRENCYID"))
                || ("BOND".equals(asset.getType()) && !rubles(security.getAttribute("FACEUNIT")))) {
            throw new IllegalArgumentException();
        }
        BigDecimal price = data == null ? null : positive(data.getAttribute("LAST"));
        LocalDateTime quotedAt;
        if (price != null) {
            quotedAt = latestQuoteTime(data);
        } else {
            price = positive(security.getAttribute("PREVPRICE"));
            quotedAt = LocalDate.parse(security.getAttribute("PREVDATE")).atStartOfDay();
            if (price == null) {
                throw new IllegalArgumentException();
            }
        }
        return new MarketQuote(rublePrice(asset, security, price), quotedAt);
    }

    private LocalDateTime latestQuoteTime(Element data) {
        LocalDateTime systemTime = LocalDateTime.parse(data.getAttribute("SYSTIME").replace(' ', 'T'));
        LocalDateTime quotedAt = systemTime.toLocalDate().atTime(LocalTime.parse(data.getAttribute("TIME")));
        return quotedAt.isAfter(systemTime) ? quotedAt.minusDays(1) : quotedAt;
    }

    private BigDecimal rublePrice(Asset asset, Element security, BigDecimal price) {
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
        return price;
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
