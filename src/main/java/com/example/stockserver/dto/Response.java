package com.example.stockserver.dto;

import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;
import java.util.List;

public record Response(StockDetailsDto stockDetailsDto, LLMResponse llmResponse,
                       ConvertAnalysisResult summaryStock, List<StockHistoryDto> weeklyHistory) {
}
