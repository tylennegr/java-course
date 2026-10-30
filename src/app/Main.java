package app;

import auth.Users;
import db.Database;
import finance.Accounts;
import finance.Categories;
import finance.Ledger;
import investments.InvestmentPlans;
import investments.Portfolio;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DateTimeException;
import java.time.YearMonth;
import java.util.Scanner;

public final class Main {
    private final Scanner input = new Scanner(System.in);
    private final Users users = new Users();
    private final Accounts accounts = new Accounts();
    private final Categories categories = new Categories();
    private final Ledger ledger = new Ledger();
    private final Portfolio portfolio = new Portfolio();
    private final InvestmentPlans plans = new InvestmentPlans();
    private long userId;

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        while (true) {
            try {
                if (userId == 0) {
                    System.out.println("1 Регистрация | 2 Вход | 0 Выход");
                    switch (read("Команда")) {
                        case "1" -> System.out.println("Пользователь № "
                                + users.register(read("Почта"), readPassword()));
                        case "2" -> {
                            userId = users.authenticate(read("Почта"), readPassword());
                            System.out.println("Вход выполнен. Пользователь № " + userId);
                        }
                        case "0" -> {
                            return;
                        }
                        default -> System.out.println("Неизвестная команда");
                    }
                } else {
                    printMenu();
                    if (!handle(read("Команда"))) {
                        return;
                    }
                }
            } catch (SQLException exception) {
                System.err.println("Ошибка базы данных: " + exception.getMessage());
            } catch (IllegalArgumentException | DateTimeException | ArithmeticException exception) {
                System.err.println("Ошибка ввода: " + exception.getMessage());
            }
        }
    }

    private boolean handle(String command) throws SQLException {
        switch (command) {
            case "1" -> System.out.println("Счёт № " + accounts.addAccount(userId,
                    read("Название"), decimal("Начальный остаток")));
            case "2" -> accounts.accounts(userId).forEach(System.out::println);
            case "3" -> System.out.println("Категория № " + categories.addCategory(userId,
                    read("Название"), read("Тип INCOME/EXPENSE")));
            case "4" -> categories.categories(userId).forEach(System.out::println);
            case "5" -> addEntry();
            case "6" -> ledger.entries(userId, date("С даты YYYY-MM-DD"), date("По дату YYYY-MM-DD"))
                    .forEach(System.out::println);
            case "7" -> editEntry();
            case "8" -> {
                ledger.deleteEntry(userId, number("Номер операции"));
                System.out.println("Операция удалена");
            }
            case "9" -> {
                ledger.setBudget(userId, number("Номер категории расходов"),
                        budgetMonth("С какого месяца действует бюджет"), decimal("Лимит"));
                System.out.println("Бюджет сохранён");
            }
            case "10" -> showBudgets();
            case "11" -> showStatistics();
            case "12" -> System.out.println("Актив № " + portfolio.addAsset(read("Тикер"),
                    read("Режим торгов"), read("Название"), read("Тип STOCK/BOND/FUND")));
            case "13" -> portfolio.assets().forEach(System.out::println);
            case "14" -> {
                portfolio.setPosition(userId, number("Номер актива"), decimal("Количество"),
                        decimal("Средняя цена покупки"));
                System.out.println("Позиция сохранена");
            }
            case "15" -> {
                portfolio.deletePosition(userId, number("Номер актива"));
                System.out.println("Позиция удалена");
            }
            case "16" -> {
                portfolio.saveQuote(number("Номер актива"),
                        LocalDateTime.parse(read("Время YYYY-MM-DDTHH:MM")), decimal("Цена"));
                System.out.println("Котировка сохранена");
            }
            case "17" -> {
                portfolio.positions(userId).forEach(System.out::println);
                System.out.println(portfolio.summary(userId));
            }
            case "18" -> calculatePlan();
            case "20" -> showMetadata();
            case "0" -> {
                userId = 0;
                System.out.println("Выход из учётной записи");
            }
            case "q" -> {
                return false;
            }
            default -> System.out.println("Неизвестная команда");
        }
        return true;
    }

    private void addEntry() throws SQLException {
        long accountId = number("Номер счёта");
        long categoryId = number("Номер категории");
        String kind = read("Тип INCOME/EXPENSE");
        BigDecimal amount = decimal("Сумма");
        LocalDate date = date("Дата YYYY-MM-DD");
        String note = read("Примечание");
        System.out.println("Операция № " + ledger.addEntry(userId, accountId, categoryId, kind,
                amount, date, note));
    }

    private void editEntry() throws SQLException {
        long id = number("Номер операции");
        long accountId = number("Номер счёта");
        long categoryId = number("Номер категории");
        String kind = read("Тип INCOME/EXPENSE");
        BigDecimal amount = decimal("Сумма");
        LocalDate date = date("Дата YYYY-MM-DD");
        String note = read("Примечание");
        ledger.updateEntry(userId, id, accountId, categoryId, kind, amount, date, note);
        System.out.println("Операция изменена");
    }

    private void calculatePlan() {
        InvestmentPlans.Plan plan = plans.calculate(decimal("Начальный капитал"),
                decimal("Ежемесячное пополнение"), Math.toIntExact(number("Срок в месяцах")),
                decimal("Годовая доходность, %"), decimal("Годовая инфляция, %"));
        System.out.println("Номинальная сумма: " + plan.nominal());
        System.out.println("С учётом инфляции: " + plan.real());
    }

    private void showBudgets() throws SQLException {
        LocalDate month = budgetMonth("За какой месяц показать бюджет");
        System.out.println("Бюджеты за " + YearMonth.from(month));
        for (Ledger.BudgetStatus budget : ledger.budgets(userId, month)) {
            String status = budget.spent().compareTo(budget.limit()) <= 0
                    ? "в пределах лимита" : "лимит превышен";
            System.out.println(budget.category() + ": лимит " + budget.limit()
                    + ", потрачено " + budget.spent() + ", остаток " + budget.remaining()
                    + " — " + status);
        }
    }

    private void showStatistics() throws SQLException {
        LocalDate from = date("С даты YYYY-MM-DD");
        LocalDate to = date("По дату YYYY-MM-DD");
        Ledger.Totals totals = ledger.totals(userId, from, to);
        System.out.println("Доходы: " + totals.income() + ", расходы: " + totals.expense()
                + ", разница: " + totals.balance());
        ledger.totalsByCategory(userId, from, to).forEach(System.out::println);
    }

    private void showMetadata() throws SQLException {
        try (Connection connection = Database.connect()) {
            DatabaseMetaData metadata = connection.getMetaData();
            System.out.println(metadata.getDatabaseProductName() + " " + metadata.getDatabaseProductVersion());
            System.out.println("Драйвер: " + metadata.getDriverName());
            try (ResultSet tables = metadata.getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (tables.next()) {
                    System.out.println(tables.getString("TABLE_NAME"));
                }
            }
        }
    }

    private void printMenu() {
        System.out.println("1 Новый счёт | 2 Счета | 3 Новая категория | 4 Категории");
        System.out.println("5 Новая операция | 6 Операции | 7 Изменить операцию | 8 Удалить операцию");
        System.out.println("9 Установить бюджет | 10 Бюджеты | 11 Статистика");
        System.out.println("12 Новый актив | 13 Активы | 14 Сохранить позицию | 15 Удалить позицию");
        System.out.println("16 Сохранить котировку | 17 Портфель | 18 Рассчитать план");
        System.out.println("20 Метаданные БД | 0 Сменить пользователя | q Выход");
    }

    private String read(String label) {
        System.out.print(label + ": ");
        return input.nextLine().trim();
    }

    private String readPassword() {
        if (System.console() != null) {
            return new String(System.console().readPassword("Пароль: "));
        }
        return read("Пароль");
    }

    private long number(String label) {
        return Long.parseLong(read(label));
    }

    private BigDecimal decimal(String label) {
        return new BigDecimal(read(label));
    }

    private LocalDate date(String label) {
        return LocalDate.parse(read(label));
    }

    private LocalDate budgetMonth(String label) {
        String value = read(label + " YYYY-MM (пусто — текущий)");
        return (value.isBlank() ? YearMonth.now() : YearMonth.parse(value)).atDay(1);
    }
}
