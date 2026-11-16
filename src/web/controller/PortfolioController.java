package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.PortfolioService;
import service.QuoteService;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeParseException;
import java.util.stream.Collectors;

public final class PortfolioController {
    private final PortfolioService portfolio = new PortfolioService();
    private final QuoteService quotes = new QuoteService();
    private final Parameters parameters = new Parameters();
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        if ("GET".equals(request.getMethod())) {
            request.setAttribute("quoteRefresh", quotes.refresh(userId));
        }
        var assets = portfolio.getAvailableAssets();
        var positions = portfolio.getPositions(userId);
        request.setAttribute("assets", assets);
        request.setAttribute("assetDetails", assets.stream().collect(Collectors.toMap(asset -> asset.getId(), asset -> asset)));
        request.setAttribute("positions", positions);
        request.setAttribute("allocation", portfolio.getAllocation(positions, assets));
        request.setAttribute("summary", portfolio.getSummary(userId));
        request.setAttribute("now", LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        if (!parameters.text(request, "edit").isEmpty()) {
            long assetId = parameters.id(request, "edit");
            request.setAttribute("editing", positions.stream().filter(position -> position.getAssetId() == assetId)
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Позиция не найдена")));
        }
        views.render(request, response, "portfolio");
    }

    public void refreshQuotes(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("quoteRefresh", quotes.refresh(sessions.userId(request)));
        show(request, response);
    }

    public void addAsset(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("assetSubmitted", true);
        try {
            long assetId = portfolio.addAsset(parameters.text(request, "ticker"), parameters.text(request, "board"),
                    parameters.text(request, "assetName"), parameters.text(request, "assetType"));
            views.redirect(request, response, "/portfolio?assetId=" + assetId + "&created=1");
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() != 1062) {
                throw exception;
            }
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            request.setAttribute("error", "Актив с таким тикером и режимом торгов уже есть. Выберите его в форме позиции.");
            show(request, response);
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
