package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.LedgerService;
import web.form.OperationPeriodParser;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;

public final class StatisticsController {
    private final LedgerService ledger = new LedgerService();
    private final OperationPeriodParser periods = new OperationPeriodParser(new Parameters());
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        var period = periods.fromRequest(request);
        var totals = ledger.getTotals(userId, period.getFrom(), period.getTo());
        request.setAttribute("from", period.getFrom());
        request.setAttribute("to", period.getTo());
        request.setAttribute("totals", totals);
        request.setAttribute("balance", totals.balance());
        request.setAttribute("categoryTotals", ledger.getTotalsByCategory(userId, period.getFrom(), period.getTo()));
        views.render(request, response, "statistics");
    }
}
