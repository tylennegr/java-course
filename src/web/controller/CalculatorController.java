package web.controller;

import investments.InvestmentCalculator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import web.http.Parameters;
import web.view.Views;
import java.math.BigDecimal;

public final class CalculatorController {
    private final InvestmentCalculator calculator = new InvestmentCalculator();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        Views.render(request, response, "calculator");
    }

    public void calculate(HttpServletRequest request, HttpServletResponse response) throws Exception {
        try {
            BigDecimal capital = Parameters.decimal(request, "capital", "Начальный капитал");
            BigDecimal contribution = Parameters.decimal(request, "contribution", "Ежемесячное пополнение");
            int months = Parameters.positiveInteger(request, "months", "Срок в месяцах");
            BigDecimal returnRate = Parameters.decimal(request, "returnRate", "Доходность");
            BigDecimal inflationRate = Parameters.decimal(request, "inflationRate", "Инфляция");
            request.setAttribute("plan", calculator.calculate(capital, contribution, months, returnRate, inflationRate));
            request.setAttribute("invested", capital.add(contribution.multiply(BigDecimal.valueOf(months))));
        } catch (IllegalArgumentException | ArithmeticException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
        }
        show(request, response);
    }

}
