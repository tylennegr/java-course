package service;

import model.CategoryTotal;
import model.DatedTotals;
import model.OperationPeriod;
import model.Totals;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

public final class StatisticsService {
    private static final LocalDate MIN_DATE = LocalDate.of(1000, 1, 1);
    private static final Locale RUSSIAN = Locale.forLanguageTag("ru-RU");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL uuuu", RUSSIAN);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", RUSSIAN);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu");
    private final LedgerService ledger = new LedgerService();

    public Report getReport(long userId, OperationPeriod period) throws SQLException {
        LocalDate from = period.getFrom();
        LocalDate to = period.getTo();
        boolean monthly = !to.plusDays(1).isBefore(from.plusMonths(3));
        List<DatedTotals> grouped = ledger.getPeriodTotals(userId, from, to, monthly);
        Totals totals = sum(grouped);
        BigDecimal biggestBar = grouped.stream().map(row -> row.totals().getIncome().max(row.totals().getExpense()))
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        List<ChartPeriod> chart = grouped.stream().map(row -> chartPeriod(row, period, monthly, biggestBar)).toList();

        LocalDate previousFrom = from.minusDays(ChronoUnit.DAYS.between(from, to) + 1);
        LocalDate previousTo = from.minusDays(1);
        String previousRange = null;
        List<Comparison> comparison = List.of();
        if (!previousFrom.isBefore(MIN_DATE)) {
            Totals previous = ledger.getTotals(userId, previousFrom, previousTo);
            previousRange = dateRange(previousFrom, previousTo, DATE);
            comparison = List.of(compare("Доходы", totals.getIncome(), previous.getIncome()),
                    compare("Расходы", totals.getExpense(), previous.getExpense()),
                    compare("Разница", totals.balance(), previous.balance()));
        }

        var categories = ledger.getTotalsByCategory(userId, from, to);
        return new Report(totals, monthly, chart, previousRange, comparison,
                categoryShares(categories, "INCOME"), categoryShares(categories, "EXPENSE"));
    }

    private List<CategoryShare> categoryShares(List<CategoryTotal> categories, String kind) {
        var matchingCategories = categories.stream().filter(category -> kind.equals(category.getKind())).toList();
        BigDecimal total = matchingCategories.stream().map(CategoryTotal::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return matchingCategories.stream().map(category -> new CategoryShare(category.getCategory(),
                category.getAmount(), percentage(category.getAmount(), total))).toList();
    }

    private Totals sum(List<DatedTotals> grouped) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (var group : grouped) {
            income = income.add(group.totals().getIncome());
            expense = expense.add(group.totals().getExpense());
        }
        return new Totals(income, expense);
    }

    private ChartPeriod chartPeriod(DatedTotals group, OperationPeriod period, boolean monthly, BigDecimal max) {
        LocalDate start = monthly ? group.date().withDayOfMonth(1)
                : group.date().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = monthly ? start.with(TemporalAdjusters.lastDayOfMonth()) : start.plusDays(6);
        LocalDate from = start.isBefore(period.getFrom()) ? period.getFrom() : start;
        LocalDate to = end.isAfter(period.getTo()) ? period.getTo() : end;
        String label = monthly ? MONTH.format(start) : dateRange(from, to, SHORT_DATE);
        BigDecimal income = group.totals().getIncome();
        BigDecimal expense = group.totals().getExpense();
        return new ChartPeriod(label, dateRange(from, to, DATE), income, expense,
                percentage(income, max), percentage(expense, max));
    }

    private Comparison compare(String label, BigDecimal current, BigDecimal previous) {
        BigDecimal difference = current.subtract(previous);
        return new Comparison(label, current, previous, difference,
                previous.signum() == 0 ? null : percentage(difference, previous.abs()));
    }

    private BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        return whole.signum() == 0 ? BigDecimal.ZERO : part.movePointRight(2).divide(whole, 2, RoundingMode.HALF_UP);
    }

    private String dateRange(LocalDate from, LocalDate to, DateTimeFormatter formatter) {
        return from.equals(to) ? formatter.format(from) : formatter.format(from) + " – " + formatter.format(to);
    }

    public record Report(Totals totals, boolean monthly, List<ChartPeriod> chart, String previousRange,
                         List<Comparison> comparison, List<CategoryShare> income, List<CategoryShare> expenses) {}

    public record ChartPeriod(String label, String range, BigDecimal income, BigDecimal expense,
                              BigDecimal incomeHeight, BigDecimal expenseHeight) {}

    public record Comparison(String label, BigDecimal current, BigDecimal previous, BigDecimal difference,
                             BigDecimal change) {}

    public record CategoryShare(String label, BigDecimal amount, BigDecimal share) {}
}
