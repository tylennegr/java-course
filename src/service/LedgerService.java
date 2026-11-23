package service;

import model.CategoryTotal;
import model.DatedTotals;
import model.Entry;
import model.Totals;
import repository.LedgerRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class LedgerService {
    private final LedgerRepository repository = new LedgerRepository();
    private final CategoryService categories = new CategoryService();

    public long addEntry(long userId, long accountId, long categoryId, String kind, BigDecimal amount,
                         LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        validateNote(note);
        validateRelations(userId, accountId, categoryId, kind);
        return repository.addEntry(userId, accountId, categoryId, kind, amount, date, note);
    }

    public void updateEntry(long userId, long entryId, long accountId, long categoryId, String kind,
                            BigDecimal amount, LocalDate date, String note) throws SQLException {
        validateEntry(kind, amount, date);
        validateNote(note);
        validateRelations(userId, accountId, categoryId, kind);
        requireUpdated(repository.updateEntry(userId, entryId, accountId, categoryId, kind, amount, date, note));
    }

    public void deleteEntry(long userId, long entryId) throws SQLException {
        requireUpdated(repository.deleteEntry(userId, entryId));
    }

    public Entry getEntry(long userId, long entryId) throws SQLException {
        return repository.findById(userId, entryId)
                .orElseThrow(() -> new IllegalArgumentException("Операция не найдена"));
    }

    public List<Entry> getEntries(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        return repository.getEntries(userId, from, to);
    }

    public Totals getTotals(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        return repository.getTotals(userId, from, to);
    }

    public List<CategoryTotal> getTotalsByCategory(long userId, LocalDate from, LocalDate to) throws SQLException {
        requirePeriod(from, to);
        return repository.getTotalsByCategory(userId, from, to);
    }

    public List<DatedTotals> getPeriodTotals(long userId, LocalDate from, LocalDate to, boolean monthly)
            throws SQLException {
        requirePeriod(from, to);
        return repository.getPeriodTotals(userId, from, to, monthly);
    }

    private void validateNote(String note) {
        if (note != null && note.length() > 500) {
            throw new IllegalArgumentException("Примечание должно содержать не более 500 символов");
        }
    }

    private void validateRelations(long userId, long accountId, long categoryId, String kind) throws SQLException {
        if (!repository.ownsAccount(userId, accountId)) {
            throw new IllegalArgumentException("Счёт не принадлежит пользователю");
        }
        if (!repository.ownsCategory(userId, categoryId, kind)) {
            throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
        }
    }

    private void requireUpdated(int updated) {
        if (updated == 0) {
            throw new IllegalArgumentException("Операция не найдена");
        }
    }

    private void validateEntry(String kind, BigDecimal amount, LocalDate date) {
        categories.requireKind(kind);
        if (amount == null || amount.signum() <= 0 || date == null
                || amount.precision() - amount.scale() > 16 || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Укажите дату и положительную сумму: до 16 цифр и 2 знаков после запятой");
        }
    }

    private void requirePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Укажите корректный период");
        }
    }

}
