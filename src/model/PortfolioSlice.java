package model;

import java.math.BigDecimal;

public final class PortfolioSlice {
    private final String type;
    private final BigDecimal value;
    private final BigDecimal share;
    private final int withoutQuote;

    public PortfolioSlice(String type, BigDecimal value, BigDecimal share, int withoutQuote) {
        this.type = type;
        this.value = value;
        this.share = share;
        this.withoutQuote = withoutQuote;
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

    public int getWithoutQuote() {
        return withoutQuote;
    }
}
