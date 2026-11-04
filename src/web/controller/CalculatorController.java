package web.controller;

import investments.InvestmentCalculator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import web.http.Parameters;
import web.view.Views;
import java.math.BigDecimal;

public final class CalculatorController {
    private final InvestmentCalculator calculator = new InvestmentCalculator();
    private final Parameters parameters = new Parameters();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        views.render(request, response, "calculator");
    }

    public void calculate(HttpServletRequest request, HttpServletResponse response) throws Exception {
        try {
            BigDecimal capital = parameters.decimal(request, "capital", "Начальный капитал");
            BigDecimal contribution = parameters.decimal(request, "contribution", "Ежемесячное пополнение");
            int months = parameters.positiveInteger(request, "months", "Срок в месяцах");
            BigDecimal returnRate = parameters.decimal(request, "returnRate", "Доходность");
            BigDecimal inflationRate = parameters.decimal(request, "inflationRate", "Инфляция");
            request.setAttribute("plan", calculator.calculate(capital, contribution, months, returnRate, inflationRate));
            request.setAttribute("invested", capital.add(contribution.multiply(BigDecimal.valueOf(months))));
        } catch (IllegalArgumentException | ArithmeticException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
        }
        show(request, response);
    }

}
