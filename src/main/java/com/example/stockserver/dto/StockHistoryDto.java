package com.example.stockserver.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StockHistoryDto(
    LocalDate date,
    BigDecimal open,
    BigDecimal high,
    BigDecimal low,
    BigDecimal close,
    Long volume
) {}
