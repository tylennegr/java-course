package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MarketQuote(BigDecimal price, LocalDateTime quotedAt) {
}
