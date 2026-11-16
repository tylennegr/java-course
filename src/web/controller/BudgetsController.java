package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.BudgetService;
import service.CategoryService;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

public final class BudgetsController {
    private final BudgetService budgets = new BudgetService();
    private final CategoryService categories = new CategoryService();
    private final Parameters parameters = new Parameters();
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        LocalDate month = month(request);
        request.setAttribute("month", YearMonth.from(month));
        request.setAttribute("today", LocalDate.now());
        request.setAttribute("budgets", budgets.getBudgets(userId, month));
        request.setAttribute("categories", categories.getCategories(userId).stream()
                .filter(category -> "EXPENSE".equals(category.getKind())).toList());
        views.render(request, response, "budgets");
    }

    public void save(HttpServletRequest request, HttpServletResponse response) throws Exception {
        LocalDate month = month(request);
        try {
            budgets.setBudget(sessions.userId(request), parameters.id(request, "categoryId"),
                    parameters.decimal(request, "limit", "Лимит"));
            views.redirect(request, response, "/budgets?month=" + YearMonth.from(month) + "&saved=1");
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
            show(request, response);
        }
    }

    public void cancel(HttpServletRequest request, HttpServletResponse response) throws Exception {
        LocalDate month = month(request);
        try {
            budgets.cancelBudget(sessions.userId(request), parameters.id(request, "categoryId"));
            views.redirect(request, response, "/budgets?month=" + YearMonth.from(month) + "&cancelled=1");
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
            show(request, response);
        }
    }

    private LocalDate month(HttpServletRequest request) {
        String value = parameters.text(request, "month");
        try {
            YearMonth month = value.isEmpty() ? YearMonth.now() : YearMonth.parse(value);
            if (month.getYear() < 1000 || month.getYear() > 9998) {
                throw new IllegalArgumentException("Месяц должен быть в диапазоне 1000–9998 годов");
            }
            return month.atDay(1);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Укажите корректный месяц");
        }
    }
}
