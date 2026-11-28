package web.http;

import jakarta.servlet.http.HttpServletRequest;
import validation.MoneyAmounts;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class Parameters {
    public String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    public BigDecimal decimal(HttpServletRequest request, String name, String label) {
        String value = text(request, name).replace(',', '.');
        if (!value.matches("[+-]?\\d{1,16}(\\.\\d{1,8})?")) {
            throw new IllegalArgumentException(label + ": введите число (до 16 цифр и 8 знаков после запятой)");
        }
        return new BigDecimal(value);
    }

    public BigDecimal money(HttpServletRequest request, String name, String label) {
        String value = text(request, name);
        if (value.length() > MoneyAmounts.MAX_LENGTH || !value.matches(MoneyAmounts.INPUT_PATTERN)) {
            throw new IllegalArgumentException(label + ": " + MoneyAmounts.FORMAT_DESCRIPTION);
        }
        BigDecimal amount = new BigDecimal(value.replace(',', '.'));
        if (!MoneyAmounts.isValid(amount)) {
            throw new IllegalArgumentException(label + ": " + MoneyAmounts.FORMAT_DESCRIPTION);
        }
        return amount;
    }

    public long id(HttpServletRequest request, String name) {
        try {
            long value = Long.parseLong(text(request, name));
            if (value <= 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Выберите корректное значение поля «" + name + "»");
        }
    }

    public int positiveInteger(HttpServletRequest request, String name, String label) {
        try {
            int value = Integer.parseInt(text(request, name));
            if (value <= 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(label + ": введите положительное целое число");
        }
    }

    public LocalDate date(HttpServletRequest request, String name, LocalDate fallback) {
        String value = text(request, name);
        if (value.isEmpty() && fallback != null) {
            return fallback;
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1000 || date.getYear() > 9999) {
                throw new IllegalArgumentException("Дата должна быть в диапазоне 1000–9999 годов");
            }
            return date;
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Укажите корректную дату в поле «" + name + "»");
        }
    }
}
