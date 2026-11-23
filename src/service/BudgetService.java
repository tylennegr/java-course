package service;

import model.BudgetStatus;
import repository.BudgetRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public final class BudgetService {
    private final BudgetRepository repository = new BudgetRepository();

    public void setBudget(long userId, long categoryId, BigDecimal limit) throws SQLException {
        validateLimit(limit);
        if (!repository.ownsExpenseCategory(userId, categoryId)) {
            throw new IllegalArgumentException("Категория не принадлежит пользователю или имеет другой тип");
        }
        repository.setBudget(userId, categoryId, LocalDate.now(), limit);
    }

    public void updateBudget(long userId, long categoryId, BigDecimal limit) throws SQLException {
        validateLimit(limit);
        if (!repository.updateBudget(userId, categoryId, LocalDate.now(), limit)) {
            throw new IllegalArgumentException("Действующий лимит для этой категории не найден");
        }
    }

    private void validateLimit(BigDecimal limit) {
        if (limit == null || limit.signum() <= 0 || limit.precision() - limit.scale() > 16
                || limit.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Укажите положительный лимит: до 16 цифр и 2 знаков после запятой");
        }
    }

    public List<BudgetStatus> getBudgets(long userId, LocalDate monthStart) throws SQLException {
        if (monthStart == null || monthStart.getDayOfMonth() != 1) {
            throw new IllegalArgumentException("Укажите первый день месяца");
        }
        return repository.getBudgets(userId, monthStart);
    }

    public void cancelBudget(long userId, long categoryId) throws SQLException {
        if (!repository.cancelBudget(userId, categoryId, LocalDate.now())) {
            throw new IllegalArgumentException("Действующий лимит для этой категории не найден");
        }
    }
}
