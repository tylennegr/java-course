package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public final class MarketQuote {
    private final BigDecimal price;
    private final LocalDateTime quotedAt;

    public MarketQuote(BigDecimal price, LocalDateTime quotedAt) {
        this.price = price;
        this.quotedAt = quotedAt;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public LocalDateTime getQuotedAt() {
        return quotedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MarketQuote that)) return false;
        return Objects.equals(price, that.price)
                && Objects.equals(quotedAt, that.quotedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(price, quotedAt);
    }

    @Override
    public String toString() {
        return "MarketQuote[" + "price=" + price + ", " + "quotedAt=" + quotedAt + "]";
    }
}
