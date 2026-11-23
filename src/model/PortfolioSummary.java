package model;

import java.math.BigDecimal;

public class PortfolioSummary {
    private BigDecimal invested;
    private BigDecimal currentValue;
    private BigDecimal profit;

    public PortfolioSummary() {
    }

    public PortfolioSummary(BigDecimal invested, BigDecimal currentValue, BigDecimal profit) {
        this.invested = invested;
        this.currentValue = currentValue;
        this.profit = profit;
    }

    public BigDecimal getInvested() {
        return invested;
    }

    public void setInvested(BigDecimal invested) {
        this.invested = invested;
    }

    public BigDecimal getCurrentValue() {
        return currentValue;
    }

    public void setCurrentValue(BigDecimal currentValue) {
        this.currentValue = currentValue;
    }

    public BigDecimal getProfit() {
        return profit;
    }

    public void setProfit(BigDecimal profit) {
        this.profit = profit;
    }

    @Override
    public String toString() {
        return "PortfolioSummary[invested=" + invested + ", currentValue=" + currentValue + ", profit=" + profit + "]";
    }
}
