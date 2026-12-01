package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.StatisticsService;
import web.form.OperationPeriodParser;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;

public final class StatisticsController {
    private final StatisticsService statistics = new StatisticsService();
    private final OperationPeriodParser periods = new OperationPeriodParser(new Parameters());
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        var period = periods.fromRequest(request);
        var report = statistics.getReport(userId, period);
        request.setAttribute("from", period.getFrom());
        request.setAttribute("to", period.getTo());
        request.setAttribute("report", report);
        request.setAttribute("totals", report.getTotals());
        request.setAttribute("balance", report.getTotals().balance());
        views.render(request, response, "statistics");
    }
}
