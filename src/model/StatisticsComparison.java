package model;

import java.math.BigDecimal;
import java.util.Objects;

public final class StatisticsComparison {
    private final String label;
    private final BigDecimal current;
    private final BigDecimal previous;
    private final BigDecimal difference;
    private final BigDecimal change;

    public StatisticsComparison(String label, BigDecimal current, BigDecimal previous, BigDecimal difference, BigDecimal change) {
        this.label = label;
        this.current = current;
        this.previous = previous;
        this.difference = difference;
        this.change = change;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getCurrent() {
        return current;
    }

    public BigDecimal getPrevious() {
        return previous;
    }

    public BigDecimal getDifference() {
        return difference;
    }

    public BigDecimal getChange() {
        return change;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof StatisticsComparison that)) return false;
        return Objects.equals(label, that.label)
                && Objects.equals(current, that.current)
                && Objects.equals(previous, that.previous)
                && Objects.equals(difference, that.difference)
                && Objects.equals(change, that.change);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, current, previous, difference, change);
    }

    @Override
    public String toString() {
        return "StatisticsComparison[" + "label=" + label + ", " + "current=" + current + ", " + "previous=" + previous + ", " + "difference=" + difference + ", " + "change=" + change + "]";
    }
}
