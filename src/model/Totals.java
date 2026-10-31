package model;

import java.math.BigDecimal;

public class Totals {
    private BigDecimal income;
    private BigDecimal expense;

    public Totals() {
    }

    public Totals(BigDecimal income, BigDecimal expense) {
        this.income = income;
        this.expense = expense;
    }

    public BigDecimal getIncome() {
        return income;
    }

    public void setIncome(BigDecimal income) {
        this.income = income;
    }

    public BigDecimal getExpense() {
        return expense;
    }

    public void setExpense(BigDecimal expense) {
        this.expense = expense;
    }

    public BigDecimal balance() {
        return income.subtract(expense);
    }

    @Override
    public String toString() {
        return "Totals[income=" + income + ", expense=" + expense + "]";
    }
}
