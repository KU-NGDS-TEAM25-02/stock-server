package com.example.stockserver.dto;

import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;

public record Response(StockDetailsDto stockDetailsDto, LLMResponse llmResponse, ConvertAnalysisResult summaryStock) {
}
