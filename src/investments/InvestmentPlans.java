package investments;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class InvestmentPlans {
    private static final MathContext PRECISION = new MathContext(20, RoundingMode.HALF_UP);

    public record Plan(BigDecimal nominal, BigDecimal real) {
    }

    public Plan calculate(BigDecimal capital, BigDecimal contribution, int months,
                          BigDecimal returnRate, BigDecimal inflationRate) {
        if (capital == null || contribution == null || returnRate == null || inflationRate == null
                || capital.signum() < 0 || contribution.signum() < 0 || months < 1 || months > 1200
                || returnRate.compareTo(BigDecimal.valueOf(-100)) <= 0
                || inflationRate.compareTo(BigDecimal.valueOf(-100)) <= 0
                || returnRate.compareTo(BigDecimal.valueOf(100)) > 0
                || inflationRate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Проверьте суммы, срок и годовые ставки в процентах");
        }
        BigDecimal monthlyReturn = BigDecimal.ONE.add(returnRate.divide(BigDecimal.valueOf(1200), PRECISION));
        BigDecimal monthlyInflation = BigDecimal.ONE.add(inflationRate.divide(BigDecimal.valueOf(1200), PRECISION));
        BigDecimal nominal = capital;
        for (int month = 0; month < months; month++) {
            nominal = nominal.multiply(monthlyReturn, PRECISION).add(contribution, PRECISION);
        }
        BigDecimal real = nominal.divide(monthlyInflation.pow(months, PRECISION), PRECISION);
        return new Plan(nominal.setScale(2, RoundingMode.HALF_UP),
                real.setScale(2, RoundingMode.HALF_UP));
    }
}
