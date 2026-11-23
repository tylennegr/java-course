package web.controller;

import investments.MoexClient;
import investments.MoexClient.Board;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.PortfolioService;
import service.QuoteService;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;
import javax.xml.stream.XMLOutputFactory;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class PortfolioController {
    private static final DateTimeFormatter QUOTE_REFRESH_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");
    private static final Set<String> MOEX_BOARDS = Set.of(Board.values()).stream()
            .map(Board::name).collect(Collectors.toUnmodifiableSet());
    private final PortfolioService portfolio = new PortfolioService();
    private final QuoteService quotes = new QuoteService();
    private final MoexClient moex = new MoexClient();
    private final Parameters parameters = new Parameters();
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        if ("GET".equals(request.getMethod())) {
            refreshQuotes(request, userId);
        }
        var assets = portfolio.getAvailableAssets();
        var positions = portfolio.getPositions(userId);
        request.setAttribute("moexBoards", Board.values());
        request.setAttribute("assetDetails", assets.stream().collect(Collectors.toMap(asset -> asset.getId(), asset -> asset)));
        request.setAttribute("positions", positions);
        request.setAttribute("allocation", portfolio.getAllocation(positions, assets));
        request.setAttribute("summary", portfolio.getSummary(userId));
        request.setAttribute("now", LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        long editingId = parameters.text(request, "edit").isEmpty() ? 0 : parameters.id(request, "edit");
        if (editingId != 0) {
            request.setAttribute("editing", positions.stream().filter(position -> position.getAssetId() == editingId)
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Позиция не найдена")));
        }
        request.setAttribute("assets", assets.stream()
                .filter(asset -> MOEX_BOARDS.contains(asset.getBoard()) || asset.getId() == editingId).toList());
        views.render(request, response, "portfolio");
    }

    public void refreshQuotes(HttpServletRequest request, HttpServletResponse response) throws Exception {
        refreshQuotes(request, sessions.userId(request));
        show(request, response);
    }

    private void refreshQuotes(HttpServletRequest request, long userId) throws SQLException {
        var refresh = quotes.refresh(userId);
        request.setAttribute("quoteRefresh", refresh);
        request.setAttribute("quoteRefreshTime", refresh.getCheckedAt().format(QUOTE_REFRESH_TIME));
    }

    public void addAsset(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("assetSubmitted", true);
        try {
            Board board = board(request);
            String ticker = parameters.text(request, "ticker");
            if (ticker.isBlank()) throw new IllegalArgumentException("Выберите инструмент Московской биржи");
            var instrument = moex.instruments(board).stream().filter(item -> item.ticker().equals(ticker))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Инструмент не найден в выбранном режиме MOEX"));
            long assetId = portfolio.addAsset(instrument.ticker(), board.name(), instrument.name(), instrument.type());
            views.redirect(request, response, "/portfolio?assetId=" + assetId + "&created=1#position-form");
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (IOException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            request.setAttribute("error", "Не удалось загрузить инструменты MOEX. Попробуйте ещё раз.");
            show(request, response);
        }
    }

    public void instruments(HttpServletRequest request, HttpServletResponse response) throws Exception {
        List<MoexClient.Instrument> instruments;
        try {
            instruments = moex.instruments(board(request));
        } catch (IOException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            return;
        }
        response.setContentType("application/xml; charset=UTF-8");
        var xml = XMLOutputFactory.newFactory().createXMLStreamWriter(response.getWriter());
        xml.writeStartDocument("UTF-8", "1.0");
        xml.writeStartElement("instruments");
        for (var instrument : instruments) {
            xml.writeEmptyElement("instrument");
            xml.writeAttribute("ticker", instrument.ticker());
            xml.writeAttribute("name", instrument.name());
            xml.writeAttribute("shortName", instrument.shortName());
            xml.writeAttribute("isin", instrument.isin());
        }
        xml.writeEndElement();
        xml.writeEndDocument();
        xml.close();
    }

    private Board board(HttpServletRequest request) {
        try {
            return Board.valueOf(parameters.text(request, "board"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Выберите доступный тип инструмента MOEX");
        }
    }

    public void savePosition(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("positionSubmitted", true);
        try {
            portfolio.setPosition(sessions.userId(request), parameters.id(request, "assetId"),
                    parameters.decimal(request, "quantity", "Количество"),
                    parameters.decimal(request, "averagePrice", "Средняя цена покупки"));
            views.redirect(request, response, "/portfolio?saved=position");
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void deletePosition(HttpServletRequest request, HttpServletResponse response) throws Exception {
        try {
            portfolio.deletePosition(sessions.userId(request), parameters.id(request, "assetId"));
            views.redirect(request, response, "/portfolio?saved=deleted");
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void saveQuote(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("quoteSubmitted", true);
        try {
            LocalDateTime quotedAt;
            try {
                quotedAt = LocalDateTime.parse(parameters.text(request, "quotedAt"));
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException("Укажите корректные дату и время котировки");
            }
            portfolio.saveQuote(sessions.userId(request), parameters.id(request, "quoteAssetId"), quotedAt,
                    parameters.decimal(request, "price", "Цена котировки"));
            views.redirect(request, response, "/portfolio?saved=quote");
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    private void formError(HttpServletRequest request, HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("error", message);
        show(request, response);
    }
}
