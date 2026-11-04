package model;

import java.time.LocalDate;

public class OperationPeriod {
    private LocalDate from;
    private LocalDate to;

    public OperationPeriod() {
    }

    public OperationPeriod(LocalDate from, LocalDate to) {
        this.from = from;
        this.to = to;
    }

    public LocalDate getFrom() {
        return from;
    }

    public void setFrom(LocalDate from) {
        this.from = from;
    }

    public LocalDate getTo() {
        return to;
    }

    public void setTo(LocalDate to) {
        this.to = to;
    }

    @Override
    public String toString() {
        return "OperationPeriod[from=" + from + ", to=" + to + "]";
    }
}
