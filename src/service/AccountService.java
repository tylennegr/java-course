package service;

import model.Account;
import repository.AccountRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public final class AccountService {
    private final AccountRepository repository = new AccountRepository();

    public long addAccount(long userId, String name, BigDecimal initialBalance) throws SQLException {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new IllegalArgumentException("Укажите название счёта длиной до 100 символов");
        }
        if (initialBalance == null || initialBalance.precision() - initialBalance.scale() > 16
                || initialBalance.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Укажите начальный остаток: до 16 цифр и 2 знаков после запятой");
        }
        return repository.insert(userId, name.trim(), initialBalance);
    }

    public List<Account> getAccounts(long userId) throws SQLException {
        return repository.findAll(userId);
    }
}
