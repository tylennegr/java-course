package model;

import java.time.LocalDate;
import java.util.Objects;

public final class DatedTotals {
    private final LocalDate date;
    private final Totals totals;

    public DatedTotals(LocalDate date, Totals totals) {
        this.date = date;
        this.totals = totals;
    }

    public LocalDate getDate() {
        return date;
    }

    public Totals getTotals() {
        return totals;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof DatedTotals that)) return false;
        return Objects.equals(date, that.date)
                && Objects.equals(totals, that.totals);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, totals);
    }

    @Override
    public String toString() {
        return "DatedTotals[" + "date=" + date + ", " + "totals=" + totals + "]";
    }
}
