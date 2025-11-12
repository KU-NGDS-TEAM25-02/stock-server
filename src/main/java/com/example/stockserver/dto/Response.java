package com.example.stockserver.dto;

public record Response(StockDetailsDto stockDetailsDto,LLMResponse llmResponse, SummaryStock summaryStock) {
}
