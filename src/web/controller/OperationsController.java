package web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.AccountService;
import service.CategoryService;
import service.LedgerService;
import web.http.Parameters;
import web.form.OperationPeriod;
import web.security.Sessions;
import web.view.Views;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.stream.Collectors;

public final class OperationsController {
    private final LedgerService ledger = new LedgerService();
    private final AccountService accounts = new AccountService();
    private final CategoryService categories = new CategoryService();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        long userId = Sessions.userId(request);
        LocalDate today = LocalDate.now();
        OperationPeriod period = OperationPeriod.fromRequest(request);
        LocalDate from = period.from();
        LocalDate to = period.to();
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
        if (!Parameters.text(request, "edit").isEmpty()) {
            request.setAttribute("editing", ledger.getEntry(userId, Parameters.id(request, "edit")));
        }
        Views.render(request, response, "operations");
    }

    public void save(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = OperationPeriod.fromRequest(request);
        try {
            long userId = Sessions.userId(request);
            long accountId = Parameters.id(request, "accountId");
            long categoryId = Parameters.id(request, "categoryId");
            String kind = Parameters.text(request, "kind");
            var amount = Parameters.decimal(request, "amount", "Сумма");
            LocalDate date = Parameters.date(request, "date", null);
            String note = Parameters.text(request, "note");
            if (Parameters.text(request, "id").isEmpty()) {
                ledger.addEntry(userId, accountId, categoryId, kind, amount, date, note);
            } else {
                ledger.updateEntry(userId, Parameters.id(request, "id"), accountId, categoryId, kind, amount, date, note);
            }
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void delete(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = OperationPeriod.fromRequest(request);
        try {
            ledger.deleteEntry(Sessions.userId(request), Parameters.id(request, "id"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        }
    }

    public void addAccount(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = OperationPeriod.fromRequest(request);
        try {
            accounts.addAccount(Sessions.userId(request), Parameters.text(request, "accountName"),
                    Parameters.decimal(request, "initialBalance", "Начальный остаток"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            duplicateOrThrow(request, response, exception, "Счёт с таким названием уже существует");
        }
    }

    public void addCategory(HttpServletRequest request, HttpServletResponse response) throws Exception {
        OperationPeriod period = OperationPeriod.fromRequest(request);
        try {
            categories.addCategory(Sessions.userId(request), Parameters.text(request, "categoryName"),
                    Parameters.text(request, "categoryKind"));
            redirectToPeriod(request, response, period);
        } catch (IllegalArgumentException exception) {
            formError(request, response, exception.getMessage());
        } catch (SQLException exception) {
            duplicateOrThrow(request, response, exception, "Категория такого типа с этим названием уже существует");
        }
    }

    private void formError(HttpServletRequest request, HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("error", message);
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
        // Dates are parsed before adding them to a URL; arbitrary request text never enters Location.
        Views.redirect(request, response, "/operations?from=" + period.from() + "&to=" + period.to() + "&saved=1");
    }
}
