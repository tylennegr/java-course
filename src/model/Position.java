package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Position {
    private long assetId;
    private String ticker;
    private BigDecimal quantity;
    private BigDecimal averagePrice;
    private BigDecimal latestPrice;
    private BigDecimal invested;
    private BigDecimal currentValue;
    private BigDecimal profit;
    private LocalDateTime quotedAt;

    public Position() {
    }

    public Position(long assetId, String ticker, BigDecimal quantity, BigDecimal averagePrice, BigDecimal latestPrice, BigDecimal invested, BigDecimal currentValue, BigDecimal profit) {
        this.assetId = assetId;
        this.ticker = ticker;
        this.quantity = quantity;
        this.averagePrice = averagePrice;
        this.latestPrice = latestPrice;
        this.invested = invested;
        this.currentValue = currentValue;
        this.profit = profit;
    }

    public long getAssetId() {
        return assetId;
    }

    public void setAssetId(long assetId) {
        this.assetId = assetId;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAveragePrice() {
        return averagePrice;
    }

    public void setAveragePrice(BigDecimal averagePrice) {
        this.averagePrice = averagePrice;
    }

    public BigDecimal getLatestPrice() {
        return latestPrice;
    }

    public void setLatestPrice(BigDecimal latestPrice) {
        this.latestPrice = latestPrice;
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

    public LocalDateTime getQuotedAt() {
        return quotedAt;
    }

    public void setQuotedAt(LocalDateTime quotedAt) {
        this.quotedAt = quotedAt;
    }

    @Override
    public String toString() {
        return "Position[assetId=" + assetId + ", ticker=" + ticker + ", quantity=" + quantity + ", averagePrice=" + averagePrice + ", latestPrice=" + latestPrice + ", invested=" + invested + ", currentValue=" + currentValue + ", profit=" + profit + "]";
    }
}
