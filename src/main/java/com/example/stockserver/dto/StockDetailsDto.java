package com.example.stockserver.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StockDetailsDto(

    String ticker,
    BigDecimal price,
    BigDecimal open,
    BigDecimal high,
    BigDecimal low,
    Long volume,
    LocalDate latestTradingDay,
    BigDecimal previousClose,
    BigDecimal change,
    String changePercent,

    String name,
    String description,
    String industry,
    String sector,
    Long marketCapitalization,
    BigDecimal peRatio,
    BigDecimal dividendYield,
    BigDecimal week52High,
    BigDecimal week52Low
) {

}
