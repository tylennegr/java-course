package model;

import java.math.BigDecimal;

public final class PortfolioSlice {
    private final String type;
    private final BigDecimal value;
    private final BigDecimal share;

    public PortfolioSlice(String type, BigDecimal value, BigDecimal share) {
        this.type = type;
        this.value = value;
        this.share = share;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public BigDecimal getShare() {
        return share;
    }
}
