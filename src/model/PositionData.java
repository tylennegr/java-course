package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class PositionData {
    private long assetId;
    private String ticker;
    private BigDecimal quantity;
    private BigDecimal purchaseCost;
    private BigDecimal price;
    private LocalDateTime quotedAt;

    public PositionData() {
    }

    public PositionData(long assetId, String ticker, BigDecimal quantity, BigDecimal purchaseCost, BigDecimal price) {
        this.assetId = assetId;
        this.ticker = ticker;
        this.quantity = quantity;
        this.purchaseCost = purchaseCost;
        this.price = price;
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
        return averagePrice(purchaseCost, quantity);
    }

    public BigDecimal getPurchaseCost() {
        return purchaseCost;
    }

    public static BigDecimal averagePrice(BigDecimal purchaseCost, BigDecimal quantity) {
        return purchaseCost.divide(quantity, 4, RoundingMode.HALF_UP);
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public LocalDateTime getQuotedAt() {
        return quotedAt;
    }

    public void setQuotedAt(LocalDateTime quotedAt) {
        this.quotedAt = quotedAt;
    }

    @Override
    public String toString() {
        return "PositionData[assetId=" + assetId + ", ticker=" + ticker + ", quantity=" + quantity
                + ", purchaseCost=" + purchaseCost + ", price=" + price + "]";
    }
}
