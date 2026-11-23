package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.AccountService;
import service.CategoryService;
import service.LedgerService;
import web.http.Parameters;
import model.OperationPeriod;
import web.form.OperationPeriodParser;
import web.security.Sessions;
import web.view.Views;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.stream.Collectors;

public final class OperationsController {
    private final Parameters parameters = new Parameters();
    private final Sessions sessions = new Sessions();
    private final Views views = new Views();
    private final OperationPeriodParser periodParser = new OperationPeriodParser(parameters);
    private final LedgerService ledger = new LedgerService();
    private final AccountService accounts = new AccountService();
    private final CategoryService categories = new CategoryService();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = sessions.userId(request);
        LocalDate today = LocalDate.now();
        OperationPeriod period = periodParser.fromRequest(request);
        LocalDate from = period.getFrom();
        LocalDate to = period.getTo();
        request.setAttribute("from", from);
        request.setAttribute("to", to);
        request.setAttribute("today", today);
        var accountList = accounts.getAccounts(userId);
        var categoryList = categories.getCategories(userId);
        request.setAttribute("accounts", accountList);
        request.setAttribute("categories", categoryList);
        request.setAttribute("accountNames", accountList.stream().collect(Collectors.toMap(a -> a.getId(), a -> a.getName())));
        request.setAttribute("categoryNames", categoryList.stream().collect(Collectors.toMap(c -> c.getId(), c -> c.getName())));
        request.setAttribute("entries", ledger.getEntries(userId, from, to));
        var totals = ledger.getTotals(userId, from, to);
        request.setAttribute("totals", totals);
        request.setAttribute("balance", totals.balance());
        String editParameter = Boolean.TRUE.equals(request.getAttribute("submitted")) ? "id" : "edit";
        if (!parameters.text(request, editParameter).isEmpty()) {
            request.setAttribute("editing", ledger.getEntry(userId, parameters.id(request, editParameter)));
        }
        String categoryParameter = "/categories/rename".equals(request.getAttribute("formErrorPath"))
                ? "managedCategoryId" : "editCategory";
        String categoryId = parameters.text(request, categoryParameter);
        categoryList.stream().filter(category -> Long.toString(category.getId()).equals(categoryId))
                .findFirst().ifPresent(category -> request.setAttribute("editingCategory", category));
        views.render(request, response, "operations");
    }

    public void save(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            long userId = sessions.userId(request);
            long accountId = parameters.id(request, "accountId");
            long categoryId = parameters.id(request, "categoryId");
            String kind = parameters.text(request, "kind");
            var amount = parameters.decimal(request, "amount", "Сумма");
            LocalDate date = parameters.date(request, "date", null);
            String note = parameters.text(request, "note");
            if (parameters.text(request, "id").isEmpty()) {
                ledger.addEntry(userId, accountId, categoryId, kind, amount, date, note);
            } else {
                ledger.updateEntry(userId, parameters.id(request, "id"), accountId, categoryId, kind, amount, date, note);
            }
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void delete(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            ledger.deleteEntry(sessions.userId(request), parameters.id(request, "id"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void addAccount(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            accounts.addAccount(sessions.userId(request), parameters.text(request, "accountName"),
                    parameters.decimal(request, "initialBalance", "Начальный баланс"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            duplicateOrThrow(request, response, exception, "Счёт с таким названием уже существует");
        }
    }

    public void addCategory(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            categories.addCategory(sessions.userId(request), parameters.text(request, "categoryName"),
                    parameters.text(request, "categoryKind"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            duplicateOrThrow(request, response, exception, "Категория такого типа с этим названием уже существует");
        }
    }

    public void renameCategory(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            categories.updateCategory(sessions.userId(request), parameters.id(request, "managedCategoryId"),
                    parameters.text(request, "managedCategoryName"), parameters.text(request, "managedCategoryKind"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            duplicateOrThrow(request, response, exception, "Категория этого типа с таким названием уже существует");
        }
    }

    public void deleteCategory(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = periodParser.fromRequest(request);
        try {
            categories.deleteCategory(sessions.userId(request), parameters.id(request, "managedCategoryId"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    private void formError(HttpServletRequest request, HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("error", message);
        request.setAttribute("formErrorPath", request.getPathInfo());
        request.setAttribute("submitted", "/save".equals(request.getPathInfo()));
        show(request, response);
    }

    private void duplicateOrThrow(HttpServletRequest request, HttpServletResponse response,
                                  SQLException exception, String message) throws Exception {
        if (exception.getErrorCode() != 1062) {
            throw exception;
        }
        formError(request, response, message);
    }

    private void redirectToPeriod(HttpServletRequest request, HttpServletResponse response, OperationPeriod period) throws Exception {
        views.redirect(request, response, "/operations?from=" + period.getFrom() + "&to=" + period.getTo() + "&saved=1");
    }
}
