package model;

import java.util.List;
import java.util.Objects;

public final class StatisticsReport {
    private final Totals totals;
    private final boolean monthly;
    private final List<StatisticsChartPeriod> chart;
    private final String previousRange;
    private final List<StatisticsComparison> comparison;
    private final List<CategoryShare> income;
    private final List<CategoryShare> expenses;

    public StatisticsReport(Totals totals, boolean monthly, List<StatisticsChartPeriod> chart, String previousRange, List<StatisticsComparison> comparison, List<CategoryShare> income, List<CategoryShare> expenses) {
        this.totals = totals;
        this.monthly = monthly;
        this.chart = chart;
        this.previousRange = previousRange;
        this.comparison = comparison;
        this.income = income;
        this.expenses = expenses;
    }

    public Totals getTotals() {
        return totals;
    }

    public boolean isMonthly() {
        return monthly;
    }

    public List<StatisticsChartPeriod> getChart() {
        return chart;
    }

    public String getPreviousRange() {
        return previousRange;
    }

    public List<StatisticsComparison> getComparison() {
        return comparison;
    }

    public List<CategoryShare> getIncome() {
        return income;
    }

    public List<CategoryShare> getExpenses() {
        return expenses;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof StatisticsReport that)) return false;
        return Objects.equals(totals, that.totals)
                && monthly == that.monthly
                && Objects.equals(chart, that.chart)
                && Objects.equals(previousRange, that.previousRange)
                && Objects.equals(comparison, that.comparison)
                && Objects.equals(income, that.income)
                && Objects.equals(expenses, that.expenses);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totals, monthly, chart, previousRange, comparison, income, expenses);
    }

    @Override
    public String toString() {
        return "StatisticsReport[" + "totals=" + totals + ", " + "monthly=" + monthly + ", " + "chart=" + chart + ", " + "previousRange=" + previousRange + ", " + "comparison=" + comparison + ", " + "income=" + income + ", " + "expenses=" + expenses + "]";
    }
}
