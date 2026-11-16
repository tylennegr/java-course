package model;

import java.time.LocalDateTime;
import java.util.List;

public final class QuoteRefresh {
    private final int updated;
    private final LocalDateTime checkedAt;
    private final List<String> messages;

    public QuoteRefresh(int updated, LocalDateTime checkedAt, List<String> messages) {
        this.updated = updated;
        this.checkedAt = checkedAt;
        this.messages = List.copyOf(messages);
    }

    public int getUpdated() {
        return updated;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public List<String> getMessages() {
        return messages;
    }
}
