package web.controller;

import investments.InvestmentCalculator;
import validation.MoneyAmounts;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import web.http.Parameters;
import web.view.Views;
import java.math.BigDecimal;
import java.util.List;

public final class CalculatorController {
    private static final List<InvestmentCalculator.TaxRate> TAX_RATES =
            List.of(InvestmentCalculator.TaxRate.THIRTEEN, InvestmentCalculator.TaxRate.FIFTEEN);

    private final InvestmentCalculator calculator = new InvestmentCalculator();
    private final Parameters parameters = new Parameters();
    private final Views views = new Views();

    public void show(HttpServletRequest request, HttpServletResponse response) throws Exception {
        request.setAttribute("moneyPattern", MoneyAmounts.INPUT_PATTERN);
        request.setAttribute("moneyMaxLength", MoneyAmounts.MAX_LENGTH);
        request.setAttribute("moneyFormat", MoneyAmounts.FORMAT_DESCRIPTION);
        request.setAttribute("taxRates", TAX_RATES);
        views.render(request, response, "calculator");
    }

    public void calculate(HttpServletRequest request, HttpServletResponse response) throws Exception {
        try {
            InvestmentCalculator.Mode mode;
            try {
                mode = InvestmentCalculator.Mode.valueOf(parameters.text(request, "mode"));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Выберите режим расчёта");
            }
            BigDecimal capital = mode == InvestmentCalculator.Mode.CAPITAL ? BigDecimal.ZERO
                    : parameters.money(request, "capital", "Начальный капитал");
            BigDecimal contribution = mode == InvestmentCalculator.Mode.CONTRIBUTION ? BigDecimal.ZERO
                    : parameters.money(request, "contribution", "Пополнение за период");
            int months = mode == InvestmentCalculator.Mode.TERM ? 1
                    : parameters.positiveInteger(request, "months", "Срок в месяцах");
            BigDecimal returnRate = mode == InvestmentCalculator.Mode.RETURN ? BigDecimal.ZERO
                    : parameters.decimal(request, "returnRate", "Доходность");
            BigDecimal inflationRate = parameters.decimal(request, "inflationRate", "Инфляция");
            int frequency = parameters.positiveInteger(request, "frequency", "Периодичность пополнений");
            BigDecimal target = mode == InvestmentCalculator.Mode.FUTURE ? null
                    : parameters.money(request, "target", "Целевая сумма");
            String basis = mode == InvestmentCalculator.Mode.FUTURE ? "nominal" : parameters.text(request, "basis");
            if (!basis.equals("nominal") && !basis.equals("real"))
                throw new IllegalArgumentException("Выберите, в каких ценах задана цель");
            InvestmentCalculator.TaxRate taxRate = InvestmentCalculator.TaxRate.NONE;
            if ("on".equals(parameters.text(request, "taxEnabled"))) {
                String selectedTaxRate = parameters.text(request, "taxRate");
                taxRate = TAX_RATES.stream().filter(option -> option.name().equals(selectedTaxRate)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Выберите ставку налога из списка"));
            }
            request.setAttribute("result", calculator.solve(mode, capital, contribution, months, returnRate,
                    inflationRate, frequency, target, basis.equals("real"), taxRate));
        } catch (IllegalArgumentException | ArithmeticException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
        }
        show(request, response);
    }

}
