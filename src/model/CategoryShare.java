package model;

import java.math.BigDecimal;
import java.util.Objects;

public final class CategoryShare {
    private final String label;
    private final BigDecimal amount;
    private final BigDecimal share;

    public CategoryShare(String label, BigDecimal amount, BigDecimal share) {
        this.label = label;
        this.amount = amount;
        this.share = share;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getShare() {
        return share;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CategoryShare that)) return false;
        return Objects.equals(label, that.label)
                && Objects.equals(amount, that.amount)
                && Objects.equals(share, that.share);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, amount, share);
    }

    @Override
    public String toString() {
        return "CategoryShare[" + "label=" + label + ", " + "amount=" + amount + ", " + "share=" + share + "]";
    }
}
