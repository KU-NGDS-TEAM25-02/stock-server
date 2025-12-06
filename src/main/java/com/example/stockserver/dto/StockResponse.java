package com.example.stockserver.dto;

import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "stockResponses")
@Getter @Setter
public class StockResponse {

    @Id
    private String id;
    private String ticker;
    private LocalDate latestTradingDay;
    private StockDetailsDto stockDetailsDto;
    private LLMResponse llmResponse;
    private ConvertAnalysisResult summaryStock;

    public StockResponse() {
    }

    public StockResponse(LocalDate local, StockDetailsDto stockDetailsDto, LLMResponse llmResponse, ConvertAnalysisResult summaryStock) {
        this.ticker=stockDetailsDto.ticker();
        this.latestTradingDay=local;
        this.stockDetailsDto = stockDetailsDto;
        this.llmResponse = llmResponse;
        this.summaryStock = summaryStock;
    }


}
