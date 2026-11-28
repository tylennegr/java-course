package validation;

import java.math.BigDecimal;

public final class MoneyAmounts {
    public static final int MAX_LENGTH = 16;
    public static final BigDecimal MAX_VALUE = new BigDecimal("9999999999999.99");
    public static final String INPUT_PATTERN = "[0-9]{1,13}([.,][0-9]{1,2})?";
    public static final String FORMAT_DESCRIPTION =
            "Укажите сумму от 0 до 9 999 999 999 999,99 ₽: до 16 символов вместе с разделителем и до 2 знаков после него";

    private MoneyAmounts() {
    }

    public static boolean isValid(BigDecimal amount) {
        return amount != null && amount.signum() >= 0 && amount.compareTo(MAX_VALUE) <= 0
                && amount.scale() <= 2;
    }
}
