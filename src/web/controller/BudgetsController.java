package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.BudgetStatus;
import service.BudgetService;
import service.CategoryService;
import web.http.Parameters;
import web.security.Sessions;
import web.view.Views;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.stream.Collectors;

public final class BudgetsController {
    private final BudgetService budgets = new BudgetService();
    private final CategoryService categories = new CategoryService();
    private final Parameters parameters = new Parameters();
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        LocalDate month = month(request);
        LocalDate today = LocalDate.now();
        LocalDate currentMonth = today.withDayOfMonth(1);
        boolean editableMonth = month.equals(currentMonth);
        var monthlyBudgets = budgets.getBudgets(userId, month);
        var currentBudgets = editableMonth ? monthlyBudgets : budgets.getBudgets(userId, currentMonth);
        var budgetedCategories = currentBudgets.stream().map(BudgetStatus::getCategoryId).collect(Collectors.toSet());
        var expenseCategories = categories.getCategories(userId).stream()
                .filter(category -> "EXPENSE".equals(category.getKind())).toList();
        BigDecimal limitTotal = monthlyBudgets.stream().map(BudgetStatus::getLimit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal spentTotal = monthlyBudgets.stream().map(BudgetStatus::getSpent).reduce(BigDecimal.ZERO, BigDecimal::add);

        request.setAttribute("month", YearMonth.from(month));
        request.setAttribute("today", today);
        request.setAttribute("editableMonth", editableMonth);
        request.setAttribute("budgets", monthlyBudgets);
        request.setAttribute("hasExpenseCategories", !expenseCategories.isEmpty());
        request.setAttribute("categories", expenseCategories.stream()
                .filter(category -> !budgetedCategories.contains(category.getId())).toList());
        request.setAttribute("limitTotal", limitTotal);
        request.setAttribute("spentTotal", spentTotal);
        request.setAttribute("remainingTotal", limitTotal.subtract(spentTotal));
        if (editableMonth && !parameters.text(request, "edit").isEmpty()) {
            long categoryId = parameters.id(request, "edit");
            currentBudgets.stream().filter(budget -> budget.getCategoryId() == categoryId).findFirst()
                    .ifPresent(budget -> request.setAttribute("editingBudget", budget));
        }
        views.render(request, response, "budgets");
    }

    public void save(HttpServletRequest request, HttpServletResponse response) throws Exception {
        LocalDate month = month(request);
        try {
            long userId = sessions.userId(request);
            BigDecimal limit = parameters.decimal(request, "limit", "Лимит");
            if (parameters.text(request, "edit").isEmpty()) {
                budgets.setBudget(userId, parameters.id(request, "categoryId"), limit);
            } else {
                if (!month.equals(LocalDate.now().withDayOfMonth(1))) {
                    throw new IllegalArgumentException("Редактирование доступно для текущего месяца");
                }
                budgets.updateBudget(userId, parameters.id(request, "edit"), limit);
            }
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
            if (!month.equals(LocalDate.now().withDayOfMonth(1))) {
                throw new IllegalArgumentException("Отмена лимита доступна для текущего месяца");
            }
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
