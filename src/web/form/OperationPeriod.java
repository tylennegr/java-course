package web.form;

import jakarta.servlet.http.HttpServletRequest;
import web.http.Parameters;
import java.time.LocalDate;

public record OperationPeriod(LocalDate from, LocalDate to) {
    public static OperationPeriod fromRequest(HttpServletRequest request) {
        LocalDate today = LocalDate.now();
        LocalDate from = Parameters.date(request, "from", today.withDayOfMonth(1));
        LocalDate to = Parameters.date(request, "to", today.withDayOfMonth(today.lengthOfMonth()));
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Начало периода не должно быть позже его окончания");
        }
        return new OperationPeriod(from, to);
    }
}
