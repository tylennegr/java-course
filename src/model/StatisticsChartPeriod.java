package model;

import java.math.BigDecimal;
import java.util.Objects;

public final class StatisticsChartPeriod {
    private final String label;
    private final String range;
    private final BigDecimal income;
    private final BigDecimal expense;
    private final BigDecimal incomeHeight;
    private final BigDecimal expenseHeight;

    public StatisticsChartPeriod(String label, String range, BigDecimal income, BigDecimal expense, BigDecimal incomeHeight, BigDecimal expenseHeight) {
        this.label = label;
        this.range = range;
        this.income = income;
        this.expense = expense;
        this.incomeHeight = incomeHeight;
        this.expenseHeight = expenseHeight;
    }

    public String getLabel() {
        return label;
    }

    public String getRange() {
        return range;
    }

    public BigDecimal getIncome() {
        return income;
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public BigDecimal getIncomeHeight() {
        return incomeHeight;
    }

    public BigDecimal getExpenseHeight() {
        return expenseHeight;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof StatisticsChartPeriod that)) return false;
        return Objects.equals(label, that.label)
                && Objects.equals(range, that.range)
                && Objects.equals(income, that.income)
                && Objects.equals(expense, that.expense)
                && Objects.equals(incomeHeight, that.incomeHeight)
                && Objects.equals(expenseHeight, that.expenseHeight);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, range, income, expense, incomeHeight, expenseHeight);
    }

    @Override
    public String toString() {
        return "StatisticsChartPeriod[" + "label=" + label + ", " + "range=" + range + ", " + "income=" + income + ", " + "expense=" + expense + ", " + "incomeHeight=" + incomeHeight + ", " + "expenseHeight=" + expenseHeight + "]";
    }
}
