package com.example.stockserver;

import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;
import com.example.stockserver.dto.LLMResponse;
import com.example.stockserver.dto.Response;
import com.example.stockserver.dto.StockDetailsDto;
import com.example.stockserver.dto.StockResponse;
import com.example.stockserver.dto.StockResponseRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class StockService {

    private final WebClient webClient;
    private final String apiKey;
    private final LLMService llmService;
    private final StockResponseRepository stockResponseRepository;
    private final AnalysisService analysisService;

    public StockService(WebClient.Builder webClientBuilder,
                        @Value("${api.alphavantage.key}") String apiKey, LLMService llmService
        , StockResponseRepository stockResponseRepository,AnalysisService analysisService) {
        this.webClient = webClientBuilder.baseUrl("https://www.alphavantage.co").build();
        this.apiKey = apiKey;
        this.llmService = llmService;
        this.stockResponseRepository=stockResponseRepository;
        this.analysisService=analysisService;
    }

    //asdasdasddas
    public Response getStockDetails(String ticker) {
        LocalDate now = LocalDate.now();
        Optional<StockResponse> cachedResponse = stockResponseRepository
            .findByTickerAndLatestTradingDay(ticker, now);
        if (cachedResponse.isPresent()) {
            StockResponse responseFromDb = cachedResponse.get();
            return new Response(
                responseFromDb.getStockDetailsDto(),
                responseFromDb.getLlmResponse(),
                responseFromDb.getSummaryStock()
            );
        }

        Mono<StockDetailsDto> detailsMono = Mono.zip(
            fetchQuote(ticker),
            fetchOverview(ticker)
        ).map(tuple -> {
            return parseStockDetails(tuple.getT1(), tuple.getT2());
        });
        StockDetailsDto result=detailsMono.block();

        LLMResponse llmResponse=llmService.convertDescription(result.description());//이게키워드
        String krDescription = llmService.convertToKR(result.description());
        
        //외부랑 통신 필요
        ConvertAnalysisResult convertAnalysisResult=analysisService.fetchAnalysis(ticker);
        
        StockDetailsDto tenasDto=new StockDetailsDto(result.ticker(),result.price(),result.open(),
            result.high(),result.low(),result.volume(),result.latestTradingDay(),result.previousClose(),
            result.change(),result.changePercent(),result.name(),krDescription,result.industry(),
            result.sector(), result.marketCapitalization(), result.peRatio(),result.dividendYield(),result.week52High(),result.week52Low());
        StockResponse response=new StockResponse(now,tenasDto,llmResponse,convertAnalysisResult);
        stockResponseRepository.save(response);
        return new Response(tenasDto,llmResponse,convertAnalysisResult);
    }

    public String llmTest(){
        return llmService.test();
    }


    private Mono<JsonNode> fetchQuote(String ticker) {
        return webClient.get()
            .uri(uriBuilder -> uriBuilder
                .path("/query")
                .queryParam("function", "GLOBAL_QUOTE")
                .queryParam("symbol", ticker)
                .queryParam("apikey", apiKey)
                .build())
            .retrieve()
            .bodyToMono(JsonNode.class)
            .map(node -> node.path("Global Quote"));
    }

    private Mono<JsonNode> fetchOverview(String ticker) {
        return webClient.get()
            .uri(uriBuilder -> uriBuilder
                .path("/query")
                .queryParam("function", "OVERVIEW")
                .queryParam("symbol", ticker)
                .queryParam("apikey", apiKey)
                .build())
            .retrieve()
            .bodyToMono(JsonNode.class);
    }

    private StockDetailsDto parseStockDetails(JsonNode quote, JsonNode overview) {

        if (quote.isEmpty() || overview.isEmpty() || overview.has("Information")) {
            String errorMsg = overview.path("Information").asText("API 호출 한도에 도달했거나 종목 코드가 유효하지 않습니다.");
            throw new RuntimeException(errorMsg);
        }

        return new StockDetailsDto(
            safeGetString(quote, "01. symbol"),
            safeGetBigDecimal(quote, "05. price"),
            safeGetBigDecimal(quote, "02. open"),
            safeGetBigDecimal(quote, "03. high"),
            safeGetBigDecimal(quote, "04. low"),
            safeGetLong(quote, "06. volume"),
            safeGetLocalDate(quote, "07. latest trading day"),
            safeGetBigDecimal(quote, "08. previous close"),
            safeGetBigDecimal(quote, "09. change"),
            safeGetString(quote, "10. change percent"),

            safeGetString(overview, "Name"),
            safeGetString(overview, "Description"),
            safeGetString(overview, "Industry"),
            safeGetString(overview, "Sector"),
            safeGetLong(overview, "MarketCapitalization"),
            safeGetBigDecimal(overview, "PERatio"),
            safeGetBigDecimal(overview, "DividendYield"),
            safeGetBigDecimal(overview, "52WeekHigh"),
            safeGetBigDecimal(overview, "52WeekLow")
        );
    }

    private String safeGetString(JsonNode node, String fieldName) {
        return node.path(fieldName).asText(null);
    }

    private BigDecimal safeGetBigDecimal(JsonNode node, String fieldName) {
        String text = node.path(fieldName).asText(null);
        if (text == null || text.equals("None") || text.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private Long safeGetLong(JsonNode node, String fieldName) {
        String text = node.path(fieldName).asText(null);
        if (text == null || text.equals("None") || text.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private LocalDate safeGetLocalDate(JsonNode node, String fieldName) {
        String text = node.path(fieldName).asText(null);
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (Exception e) {
            return null;
        }
    }
}
