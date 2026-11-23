package web.routing;

import web.controller.AuthController;
import web.controller.BudgetsController;
import web.controller.StatisticsController;
import web.controller.PortfolioController;
import web.controller.CalculatorController;
import web.controller.OperationsController;
import web.http.Controller;
import web.view.Views;
import java.util.Map;

public final class Routes {
    private final Map<String, Controller> handlers;

    public Routes() {
        var calculator = new CalculatorController();
        var operations = new OperationsController();
        var auth = new AuthController();
        var budgets = new BudgetsController();
        var statistics = new StatisticsController();
        var portfolio = new PortfolioController();
        var views = new Views();
        handlers = Map.ofEntries(
                Map.entry("GET /", (request, response) -> views.redirect(request, response, "/calculator")),
                Map.entry("GET /calculator", calculator::show),
                Map.entry("POST /calculator", calculator::calculate),
                Map.entry("GET /login", auth::show),
                Map.entry("POST /login", auth::login),
                Map.entry("POST /logout", auth::logout),
                Map.entry("GET /budgets", budgets::show),
                Map.entry("POST /budgets/save", budgets::save),
                Map.entry("POST /budgets/cancel", budgets::cancel),
                Map.entry("GET /statistics", statistics::show),
                Map.entry("GET /portfolio", portfolio::show),
                Map.entry("GET /portfolio/instruments", portfolio::instruments),
                Map.entry("POST /portfolio/assets", portfolio::addAsset),
                Map.entry("POST /portfolio/positions", portfolio::savePosition),
                Map.entry("POST /portfolio/delete", portfolio::deletePosition),
                Map.entry("POST /portfolio/quotes", portfolio::saveQuote),
                Map.entry("POST /portfolio/refresh", portfolio::refreshQuotes),
                Map.entry("GET /operations", operations::show),
                Map.entry("POST /operations/save", operations::save),
                Map.entry("POST /operations/delete", operations::delete),
                Map.entry("POST /operations/accounts", operations::addAccount),
                Map.entry("POST /operations/categories", operations::addCategory),
                Map.entry("POST /operations/categories/rename", operations::renameCategory),
                Map.entry("POST /operations/categories/delete", operations::deleteCategory));
    }

    public Controller find(String method, String path) {
        return handlers.get(method + " " + path);
    }

    public boolean containsPath(String path) {
        return handlers.keySet().stream().anyMatch(key -> key.endsWith(" " + path));
    }
}
