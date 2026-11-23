package model;

import java.time.LocalDate;

public record DatedTotals(LocalDate date, Totals totals) {}
