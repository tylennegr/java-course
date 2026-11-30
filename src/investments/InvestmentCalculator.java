package investments;

import model.Plan;
import validation.MoneyAmounts;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class InvestmentCalculator {
    private static final int MONTHS_PER_YEAR = 12;
    private static final MathContext MC = new MathContext(30, RoundingMode.HALF_UP);
    public static final int MAX_MONTHS = 1200;
    private static final BigDecimal MIN_RATE = new BigDecimal("-100");
    private static final BigDecimal MAX_RATE = new BigDecimal("1000");
    private static final int RETURN_SCALE = 6;

    public enum Mode { FUTURE, CONTRIBUTION, CAPITAL, TERM, RETURN }

    public enum TaxRate {
        NONE(0), THIRTEEN(13), FIFTEEN(15);

        private final int percent;
        private final BigDecimal fraction;

        TaxRate(int percent) {
            this.percent = percent;
            this.fraction = BigDecimal.valueOf(percent, 2);
        }

        public int getPercent() {
            return percent;
        }

        private BigDecimal tax(BigDecimal balance, BigDecimal invested) {
            return balance.subtract(invested).max(BigDecimal.ZERO).multiply(fraction);
        }

        private BigDecimal net(BigDecimal balance, BigDecimal invested) {
            return balance.subtract(tax(balance, invested));
        }

        private BigDecimal taxableBalance(BigDecimal balance, BigDecimal invested) {
            return balance.subtract(balance.subtract(invested).multiply(fraction));
        }
    }

    public Plan calculate(BigDecimal capital, BigDecimal contribution, int months,
                          BigDecimal returnRate, BigDecimal inflationRate) {
        return calculate(capital, contribution, months, returnRate, inflationRate, 1);
    }

    public Plan calculate(BigDecimal capital, BigDecimal contribution, int months,
                          BigDecimal returnRate, BigDecimal inflationRate, int frequency) {
        validate(capital, contribution, months, returnRate, inflationRate, frequency);
        BigDecimal nominal = future(capital, contribution, months, returnRate, frequency);
        return plan(nominal, inflationRate, months);
    }

    private Plan plan(BigDecimal nominal, BigDecimal inflationRate, int months) {
        BigDecimal real = nominal.divide(factor(inflationRate).pow(months, MC), MC);
        return new Plan(roundMoney(nominal), roundMoney(real));
    }

    /** Finds the minimum supported input that meets the selected goal basis. */
    public Result solve(Mode mode, BigDecimal capital, BigDecimal contribution, int months,
                        BigDecimal returnRate, BigDecimal inflationRate, int frequency,
                        BigDecimal target, boolean realGoal) {
        return solve(mode, capital, contribution, months, returnRate, inflationRate, frequency,
                target, realGoal, TaxRate.NONE);
    }

    public Result solve(Mode mode, BigDecimal capital, BigDecimal contribution, int months,
                        BigDecimal returnRate, BigDecimal inflationRate, int frequency,
                        BigDecimal target, boolean realGoal, TaxRate taxRate) {
        if (mode == null) throw new IllegalArgumentException("Выберите режим расчёта");
        validate(capital, contribution, months, returnRate, inflationRate, frequency);
        BigDecimal solved = null;
        String note = "";
        if (mode != Mode.FUTURE) {
            money(target);
            if (target.signum() <= 0) throw new IllegalArgumentException("Цель должна быть больше нуля");
        }
        if (mode == Mode.CONTRIBUTION || mode == Mode.CAPITAL) {
            BigDecimal nominalTarget = realGoal ? target.multiply(factor(inflationRate).pow(months, MC), MC) : target;
            BigDecimal baseCapital = mode == Mode.CAPITAL ? BigDecimal.ZERO : capital;
            BigDecimal baseContribution = mode == Mode.CONTRIBUTION ? BigDecimal.ZERO : contribution;
            BigDecimal depositCount = BigDecimal.valueOf(months / frequency);
            BigDecimal baseInvested = baseCapital.add(baseContribution.multiply(depositCount));
            BigDecimal unitInvested = mode == Mode.CAPITAL ? BigDecimal.ONE : depositCount;
            BigDecimal base = future(baseCapital, baseContribution, months, returnRate, frequency);
            BigDecimal unit = future(mode == Mode.CAPITAL ? BigDecimal.ONE : BigDecimal.ZERO,
                    mode == Mode.CONTRIBUTION ? BigDecimal.ONE : BigDecimal.ZERO, months, returnRate, frequency);
            if (taxRate.net(base, baseInvested).compareTo(nominalTarget) >= 0) {
                solved = BigDecimal.ZERO.setScale(2);
            } else {
                if (unit.signum() == 0) throw unreachable("За указанный срок не наступает дата пополнения");
                BigDecimal beforeTax = nominalTarget.subtract(base).divide(unit, 2, RoundingMode.CEILING);
                // The net balance is the lesser of these two linear balances.
                BigDecimal withTax = nominalTarget.subtract(taxRate.taxableBalance(base, baseInvested))
                        .divide(taxRate.taxableBalance(unit, unitInvested), 2, RoundingMode.CEILING);
                solved = beforeTax.max(withTax);
                money(solved);
            }
            if (mode == Mode.CAPITAL) capital = solved;
            else contribution = solved;
            note = "Необходимая сумма округлена вверх до копейки; итог пересчитан с этой суммой.";
        } else if (mode == Mode.TERM) {
            if (capital.compareTo(target) >= 0) {
                BigDecimal amount = roundMoney(capital);
                return new Result(new Plan(amount, amount), BigDecimal.ZERO, capital, taxRate, BigDecimal.ZERO, 0,
                        "Цель уже достигнута начальным капиталом. Дополнительное время не требуется.", List.of());
            }
            BigDecimal nominal = capital;
            BigDecimal invested = capital;
            BigDecimal inflation = BigDecimal.ONE;
            BigDecimal monthly = factor(returnRate);
            BigDecimal monthlyInflation = factor(inflationRate);
            boolean found = false;
            for (int month = 1; month <= MAX_MONTHS; month++) {
                BigDecimal deposit = depositForMonth(contribution, frequency, month);
                nominal = endBalance(nominal, monthly, deposit);
                invested = invested.add(deposit);
                inflation = inflation.multiply(monthlyInflation, MC);
                BigDecimal net = taxRate.net(nominal, invested);
                BigDecimal value = realGoal ? net.divide(inflation, MC) : net;
                if (value.compareTo(target) >= 0) {
                    months = month;
                    solved = BigDecimal.valueOf(month);
                    found = true;
                    break;
                }
            }
            if (!found) throw unreachable("Цель не достигается ни в одном месяце в пределах 1200 месяцев при заданных ставках и пополнениях");
            note = "Первый месяц достижения цели (от 0 до 1200). При отрицательном реальном росте цель может позднее перестать выполняться.";
        } else if (mode == Mode.RETURN) {
            if (value(capital, contribution, months, MAX_RATE, inflationRate, frequency, realGoal, taxRate).compareTo(target) < 0)
                throw unreachable("Даже доходность 1000% годовых не достигает цели. Проверьте капитал, пополнения и срок");
            long low = MIN_RATE.movePointRight(RETURN_SCALE).longValueExact();
            long high = MAX_RATE.movePointRight(RETURN_SCALE).longValueExact();
            if (value(capital, contribution, months, MIN_RATE, inflationRate, frequency, realGoal, taxRate).compareTo(target) >= 0) {
                high = low;
                note = "Цель достигается уже на нижней границе поддерживаемой доходности −100% годовых.";
            } else {
                while (high - low > 1) {
                    long middle = low + (high - low) / 2;
                    BigDecimal rate = BigDecimal.valueOf(middle, RETURN_SCALE);
                    if (value(capital, contribution, months, rate, inflationRate, frequency, realGoal, taxRate).compareTo(target) >= 0) {
                        high = middle;
                    } else {
                        low = middle;
                    }
                }
                note = "Найдена минимальная годовая доходность с точностью до 6 знаков после запятой.";
            }
            returnRate = BigDecimal.valueOf(high, RETURN_SCALE);
            solved = returnRate;
        }
        List<Year> years = projection(capital, contribution, months, returnRate, frequency);
        BigDecimal nominal = years.getLast().total().closing();
        BigDecimal invested = capital.add(contribution.multiply(BigDecimal.valueOf(months / frequency)));
        BigDecimal tax = taxRate.tax(nominal, invested);
        return new Result(plan(nominal.subtract(tax), inflationRate, months), solved, invested,
                taxRate, roundMoney(tax), months, note, years);
    }

    private BigDecimal value(BigDecimal capital, BigDecimal contribution, int months, BigDecimal rate,
                             BigDecimal inflation, int frequency, boolean realGoal, TaxRate taxRate) {
        BigDecimal amount = future(capital, contribution, months, rate, frequency);
        BigDecimal invested = capital.add(contribution.multiply(BigDecimal.valueOf(months / frequency)));
        amount = taxRate.net(amount, invested);
        return realGoal ? amount.divide(factor(inflation).pow(months, MC), MC) : amount;
    }

    private BigDecimal future(BigDecimal capital, BigDecimal contribution, int months, BigDecimal rate, int frequency) {
        BigDecimal amount = capital;
        BigDecimal monthly = factor(rate);
        for (int month = 1; month <= months; month++) {
            amount = endBalance(amount, monthly, depositForMonth(contribution, frequency, month));
        }
        return amount;
    }

    private List<Year> projection(BigDecimal capital, BigDecimal contribution, int months, BigDecimal rate,
                                  int frequency) {
        List<Year> years = new ArrayList<>();
        BigDecimal balance = capital;
        BigDecimal monthly = factor(rate);
        for (int firstMonth = 1; firstMonth <= months; firstMonth += MONTHS_PER_YEAR) {
            int lastMonth = Math.min(months, firstMonth + MONTHS_PER_YEAR - 1);
            List<Period> yearMonths = new ArrayList<>(lastMonth - firstMonth + 1);
            BigDecimal yearOpening = balance;
            BigDecimal yearDeposited = BigDecimal.ZERO;
            for (int month = firstMonth; month <= lastMonth; month++) {
                BigDecimal deposit = depositForMonth(contribution, frequency, month);
                BigDecimal closing = endBalance(balance, monthly, deposit);
                yearMonths.add(new Period(balance, deposit, closing));
                yearDeposited = yearDeposited.add(deposit);
                balance = closing;
            }
            years.add(new Year(new Period(yearOpening, yearDeposited, balance), List.copyOf(yearMonths)));
        }
        return List.copyOf(years);
    }

    private BigDecimal depositForMonth(BigDecimal contribution, int frequency, int month) {
        return month % frequency == 0 ? contribution : BigDecimal.ZERO;
    }

    private BigDecimal endBalance(BigDecimal opening, BigDecimal monthly, BigDecimal deposit) {
        return opening.multiply(monthly, MC).add(deposit, MC);
    }

    private static BigDecimal roundMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal factor(BigDecimal annualRate) {
        return BigDecimal.ONE.add(annualRate.divide(BigDecimal.valueOf(1200), MC), MC);
    }

    private void validate(BigDecimal capital, BigDecimal contribution, int months,
                          BigDecimal rate, BigDecimal inflation, int frequency) {
        money(capital);
        money(contribution);
        if (months < 1 || months > MAX_MONTHS) throw new IllegalArgumentException("Срок должен быть от 1 до 1200 месяцев");
        if (frequency != 1 && frequency != 3 && frequency != 12) throw new IllegalArgumentException("Выберите ежемесячные, ежеквартальные или ежегодные пополнения");
        rate(rate);
        rate(inflation);
    }

    private void money(BigDecimal amount) {
        if (!MoneyAmounts.isValid(amount))
            throw new IllegalArgumentException(MoneyAmounts.FORMAT_DESCRIPTION
                    + "; требуемая сумма за пределами диапазона не поддерживается");
    }

    private void rate(BigDecimal rate) {
        if (rate == null || rate.compareTo(MIN_RATE) < 0 || rate.compareTo(MAX_RATE) > 0
                || rate.precision() > 40 || Math.abs((long) rate.scale()) > 20)
            throw new IllegalArgumentException("Доходность и инфляция должны быть от −100 до 1000% годовых");
    }

    private IllegalArgumentException unreachable(String reason) {
        return new IllegalArgumentException("Цель недостижима в заданных условиях: " + reason + ".");
    }

    public record Period(BigDecimal opening, BigDecimal deposited, BigDecimal closing) {
        public List<BigDecimal> roundedAmounts() {
            BigDecimal income = closing.subtract(opening).subtract(deposited);
            return List.of(roundMoney(opening), roundMoney(deposited), roundMoney(income), roundMoney(closing));
        }
    }

    public record Year(Period total, List<Period> months) {}

    public static final class Result {
        private final Plan plan;
        private final BigDecimal solved;
        private final BigDecimal invested;
        private final TaxRate taxRate;
        private final BigDecimal tax;
        private final int months;
        private final String note;
        private final List<Year> years;

        private Result(Plan plan, BigDecimal solved, BigDecimal invested, TaxRate taxRate, BigDecimal tax,
                       int months, String note, List<Year> years) {
            this.plan = plan;
            this.solved = solved;
            this.invested = invested;
            this.taxRate = taxRate;
            this.tax = tax;
            this.months = months;
            this.note = note;
            this.years = years;
        }
        public Plan getPlan() { return plan; }
        public BigDecimal getSolved() { return solved; }
        public BigDecimal getInvested() { return invested; }
        public TaxRate getTaxRate() { return taxRate; }
        public BigDecimal getTax() { return tax; }
        public int getMonths() { return months; }
        public String getNote() { return note; }
        public List<Year> getYears() { return years; }
    }
}
