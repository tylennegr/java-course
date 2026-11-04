package web.form;

import jakarta.servlet.http.HttpServletRequest;
import model.OperationPeriod;
import web.http.Parameters;
import java.time.LocalDate;

public final class OperationPeriodParser {
    private final Parameters parameters;

    public OperationPeriodParser(Parameters parameters) {
        this.parameters = parameters;
    }

    public OperationPeriod fromRequest(HttpServletRequest request) {
        LocalDate today = LocalDate.now();
        LocalDate from = parameters.date(request, "from", today.withDayOfMonth(1));
        LocalDate to = parameters.date(request, "to", today.withDayOfMonth(today.lengthOfMonth()));
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Начало периода не должно быть позже его окончания");
        }
        return new OperationPeriod(from, to);
    }
}
