package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public final class InvestmentPeriod {
    private final BigDecimal opening;
    private final BigDecimal deposited;
    private final BigDecimal closing;

    public InvestmentPeriod(BigDecimal opening, BigDecimal deposited, BigDecimal closing) {
        this.opening = opening;
        this.deposited = deposited;
        this.closing = closing;
    }

    public BigDecimal getOpening() {
        return opening;
    }

    public BigDecimal getDeposited() {
        return deposited;
    }

    public BigDecimal getClosing() {
        return closing;
    }

    public List<BigDecimal> getRoundedAmounts() {
        BigDecimal income = closing.subtract(opening).subtract(deposited);
        return List.of(roundMoney(opening), roundMoney(deposited), roundMoney(income), roundMoney(closing));
    }

    private static BigDecimal roundMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof InvestmentPeriod that)) return false;
        return Objects.equals(opening, that.opening)
                && Objects.equals(deposited, that.deposited)
                && Objects.equals(closing, that.closing);
    }

    @Override
    public int hashCode() {
        return Objects.hash(opening, deposited, closing);
    }

    @Override
    public String toString() {
        return "InvestmentPeriod[" + "opening=" + opening + ", " + "deposited=" + deposited + ", " + "closing=" + closing + "]";
    }
}
