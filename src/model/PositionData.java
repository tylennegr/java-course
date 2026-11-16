package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PositionData {
    private long assetId;
    private String ticker;
    private BigDecimal quantity;
    private BigDecimal averagePrice;
    private BigDecimal price;
    private LocalDateTime quotedAt;

    public PositionData() {
    }

    public PositionData(long assetId, String ticker, BigDecimal quantity, BigDecimal averagePrice, BigDecimal price) {
        this.assetId = assetId;
        this.ticker = ticker;
        this.quantity = quantity;
        this.averagePrice = averagePrice;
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
        return averagePrice;
    }

    public void setAveragePrice(BigDecimal averagePrice) {
        this.averagePrice = averagePrice;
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
                + ", averagePrice=" + averagePrice + ", price=" + price + "]";
    }
}
