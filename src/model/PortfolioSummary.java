package model;

import java.math.BigDecimal;

public class PortfolioSummary {
    private BigDecimal invested;
    private BigDecimal pricedInvested;
    private BigDecimal currentValue;
    private BigDecimal profit;
    private int withoutQuote;

    public PortfolioSummary() {
    }

    public PortfolioSummary(BigDecimal invested, BigDecimal pricedInvested, BigDecimal currentValue, BigDecimal profit, int withoutQuote) {
        this.invested = invested;
        this.pricedInvested = pricedInvested;
        this.currentValue = currentValue;
        this.profit = profit;
        this.withoutQuote = withoutQuote;
    }

    public BigDecimal getInvested() {
        return invested;
    }

    public void setInvested(BigDecimal invested) {
        this.invested = invested;
    }

    public BigDecimal getPricedInvested() {
        return pricedInvested;
    }

    public void setPricedInvested(BigDecimal pricedInvested) {
        this.pricedInvested = pricedInvested;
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

    public int getWithoutQuote() {
        return withoutQuote;
    }

    public void setWithoutQuote(int withoutQuote) {
        this.withoutQuote = withoutQuote;
    }

    @Override
    public String toString() {
        return "PortfolioSummary[invested=" + invested + ", pricedInvested=" + pricedInvested + ", currentValue=" + currentValue + ", profit=" + profit + ", withoutQuote=" + withoutQuote + "]";
    }
}
