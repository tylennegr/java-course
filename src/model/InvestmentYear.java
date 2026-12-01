package model;

import java.util.List;
import java.util.Objects;

public final class InvestmentYear {
    private final InvestmentPeriod total;
    private final List<InvestmentPeriod> months;

    public InvestmentYear(InvestmentPeriod total, List<InvestmentPeriod> months) {
        this.total = total;
        this.months = months;
    }

    public InvestmentPeriod getTotal() {
        return total;
    }

    public List<InvestmentPeriod> getMonths() {
        return months;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof InvestmentYear that)) return false;
        return Objects.equals(total, that.total)
                && Objects.equals(months, that.months);
    }

    @Override
    public int hashCode() {
        return Objects.hash(total, months);
    }

    @Override
    public String toString() {
        return "InvestmentYear[" + "total=" + total + ", " + "months=" + months + "]";
    }
}
