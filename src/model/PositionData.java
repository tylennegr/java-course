package model;

import java.math.BigDecimal;

public record PositionData(long assetId, String ticker, BigDecimal quantity,
                           BigDecimal averagePrice, BigDecimal price) {
}
