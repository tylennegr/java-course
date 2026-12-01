package model;

import java.util.Map;
import java.util.List;
import java.util.Objects;

public final class MoexResult {
    private final Map<Long, MarketQuote> quotes;
    private final List<String> messages;

    public MoexResult(Map<Long, MarketQuote> quotes, List<String> messages) {
        this.quotes = quotes;
        this.messages = messages;
    }

    public Map<Long, MarketQuote> getQuotes() {
        return quotes;
    }

    public List<String> getMessages() {
        return messages;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof MoexResult that)) return false;
        return Objects.equals(quotes, that.quotes)
                && Objects.equals(messages, that.messages);
    }

    @Override
    public int hashCode() {
        return Objects.hash(quotes, messages);
    }

    @Override
    public String toString() {
        return "MoexResult[" + "quotes=" + quotes + ", " + "messages=" + messages + "]";
    }
}
