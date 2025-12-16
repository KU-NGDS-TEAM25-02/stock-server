package com.example.stockserver;

import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;
import com.example.stockserver.dto.LLMResponse;
import com.example.stockserver.dto.Response;
import com.example.stockserver.dto.StockDetailsDto;
import com.example.stockserver.dto.StockHistoryDto;
import com.example.stockserver.dto.StockResponse;
import com.example.stockserver.dto.StockResponseRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class StockService {

    private final WebClient webClient;
    private final String apiKey;
    private final LLMService llmService;
    private final StockResponseRepository stockResponseRepository;
    private final AnalysisService analysisService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(StockService.class);

    public StockService(WebClient.Builder webClientBuilder,
                        @Value("${api.alphavantage.key}") String apiKey,
                        LLMService llmService,
                        StockResponseRepository stockResponseRepository,
                        AnalysisService analysisService) {
        this.webClient = webClientBuilder.baseUrl("https://api.tiingo.com").build();
        this.apiKey = apiKey;
        this.llmService = llmService;
        this.stockResponseRepository = stockResponseRepository;
        this.analysisService = analysisService;
    }

    public Response getStockDetails(String ticker) {
        LocalDate now = LocalDate.now();

        Optional<StockResponse> cachedResponse = stockResponseRepository
            .findByTickerAndLatestTradingDay(ticker, now);
        if (cachedResponse.isPresent()) {
            return mapToResponse(cachedResponse.get());
        }

        StockDetailsDto stockDetailsDto = null;
        List<StockHistoryDto> historyList = new ArrayList<>();
        boolean isMockData = false;

        try {
            JsonNode metaNode = fetchTiingoMeta(ticker).block();
            JsonNode quoteNode = fetchTiingoQuote(ticker).block();
            JsonNode historyNode = fetchTiingoHistory(ticker).block();
            stockDetailsDto = parseTiingoData(ticker, metaNode, quoteNode);
            historyList = parseTiingoHistory(historyNode);

            if (stockDetailsDto.price().equals(BigDecimal.ZERO) || historyList.isEmpty()) {
                throw new RuntimeException("Tiingo Data Empty");
            }
        } catch (Exception e) {
            log.error("Tiingo API Failed ({}). Switching to Mock Data.", e.getMessage());
            isMockData = true;
            stockDetailsDto = createMockStockDetails(ticker);
            historyList = createMockHistory();
        }

        LLMResponse llmResponse = null;
        String krDescription = null;
        String llmFinancialInfoJson = null;

        if (stockDetailsDto != null && !isMockData) {
            try {
                llmFinancialInfoJson = llmService.findTicker(ticker);

                if (llmFinancialInfoJson != null) {
                    stockDetailsDto = updateStockDetailsWithLLMInfo(stockDetailsDto, llmFinancialInfoJson);
                }

                String desc = stockDetailsDto.description();
                if (desc == null || desc.isEmpty() || desc.equals("-")) {
                    desc = stockDetailsDto.name() + " is a company in the " + stockDetailsDto.industry() + " industry.";
                }

                llmResponse = llmService.convertDescription(desc);
                krDescription = llmService.convertToKR(desc);
            } catch (Exception e) {
                log.error("LLM Error: {}", e.getMessage());
            }
        }

        ConvertAnalysisResult convertAnalysisResult = null;
        try {
            convertAnalysisResult = analysisService.fetchAnalysis(ticker);
        } catch (Exception e) {
            log.error("Analysis Error: {}", e.getMessage());
        }

        if (stockDetailsDto != null && krDescription != null) {
            stockDetailsDto = updateDescription(stockDetailsDto, krDescription);
        }

        if (stockDetailsDto != null) {
            saveToDb(now, stockDetailsDto, llmResponse, convertAnalysisResult, historyList);
        }

        return new Response(stockDetailsDto, llmResponse, convertAnalysisResult, historyList);
    }


    private Mono<JsonNode> fetchTiingoMeta(String ticker) {
        // 기업 정보: https://api.tiingo.com/tiingo/daily/<ticker>
        return webClient.get()
            .uri(u -> u.path("/tiingo/daily/" + ticker).queryParam("token", apiKey).build())
            .retrieve().bodyToMono(JsonNode.class)
            .onErrorResume(e -> Mono.empty());
    }

    private Mono<JsonNode> fetchTiingoQuote(String ticker) {
        return webClient.get()
            .uri(u -> u.path("/iex/" + ticker).queryParam("token", apiKey).build())
            .retrieve().bodyToMono(JsonNode.class)
            .onErrorResume(e -> Mono.empty());
    }

    private Mono<JsonNode> fetchTiingoHistory(String ticker) {
        // 히스토리: https://api.tiingo.com/tiingo/daily/<ticker>/prices
        LocalDate startDate = LocalDate.now().minusDays(10);
        return webClient.get()
            .uri(u -> u.path("/tiingo/daily/" + ticker + "/prices")
                .queryParam("startDate", startDate.toString())
                .queryParam("token", apiKey).build())
            .retrieve().bodyToMono(JsonNode.class)
            .onErrorResume(e -> Mono.empty());
    }


    private StockDetailsDto parseTiingoData(String ticker, JsonNode meta, JsonNode quoteArr) {
        if (meta == null || quoteArr == null) return createMockStockDetails(ticker);

        JsonNode quote = quoteArr.isArray() && !quoteArr.isEmpty() ? quoteArr.get(0) : quoteArr;

        BigDecimal price = safeGetBigDecimal(quote, "last");
        if(price.equals(BigDecimal.ZERO)) price = safeGetBigDecimal(quote, "tngoLast");

        BigDecimal open = safeGetBigDecimal(quote, "open");
        BigDecimal high = safeGetBigDecimal(quote, "high");
        BigDecimal low = safeGetBigDecimal(quote, "low");
        BigDecimal prevClose = safeGetBigDecimal(quote, "prevClose");

        BigDecimal change = price.subtract(prevClose);
        String changePercent = "0.00";
        if (prevClose.compareTo(BigDecimal.ZERO) != 0) {
            BigDecimal percent = change.divide(prevClose, 4, java.math.RoundingMode.HALF_UP).multiply(new BigDecimal(100));
            changePercent = percent.toString();
        }

        String name = meta.path("name").asText(ticker);
        String description = meta.path("description").asText("-");


        BigDecimal week52High = safeGetBigDecimal(quote, "week52High");
        BigDecimal week52Low = safeGetBigDecimal(quote, "week52Low");
        String exchangeCode = meta.path("exchangeCode").asText("-");
        String sector = meta.path("sector").asText(exchangeCode);
        String industry = meta.path("industry").asText("-");

        Long marketCap = safeGetLong(quote, "marketCap");
        BigDecimal peRatio = safeGetBigDecimal(quote, "peRatio");
        BigDecimal dividendYield = safeGetBigDecimal(quote, "dividendYield");

        return new StockDetailsDto(
            ticker, price, open, high, low, safeGetLong(quote, "volume"),
            LocalDate.now(), prevClose, change, changePercent,
            name, description, industry, sector,
            marketCap, peRatio, dividendYield, week52High, week52Low
        );
    }

    private List<StockHistoryDto> parseTiingoHistory(JsonNode historyNode) {
        List<StockHistoryDto> list = new ArrayList<>();
        if (historyNode == null || !historyNode.isArray()) return list;

        for (JsonNode node : historyNode) {
            // Tiingo History: date, open, high, low, close, volume, adjClose...
            String dateStr = node.get("date").asText(); // "2025-12-12T00:00:00.000Z"
            LocalDate date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME);

            list.add(new StockHistoryDto(
                date,
                safeGetBigDecimal(node, "open"),
                safeGetBigDecimal(node, "high"),
                safeGetBigDecimal(node, "low"),
                safeGetBigDecimal(node, "close"), // or adjClose
                safeGetLong(node, "volume")
            ));
        }
        Collections.reverse(list); // 최신순 정렬
        return list;
    }


    private StockDetailsDto createMockStockDetails(String ticker) {
        return new StockDetailsDto(ticker, new BigDecimal("150"), new BigDecimal("148"), new BigDecimal("152"), new BigDecimal("147"), 10000L, LocalDate.now(), new BigDecimal("145"), new BigDecimal("5"), "3.45", ticker + " (Mock)", "API Error Mock Data", "Tech", "-", 1000L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private List<StockHistoryDto> createMockHistory() {
        List<StockHistoryDto> list = new ArrayList<>();
        for(int i=0; i<5; i++) list.add(new StockHistoryDto(LocalDate.now().minusDays(i), new BigDecimal(100+i), new BigDecimal(105+i), new BigDecimal(95+i), new BigDecimal(102+i), 1000L));
        return list;
    }

    private StockDetailsDto updateDescription(StockDetailsDto o, String d) {
        return new StockDetailsDto(o.ticker(), o.price(), o.open(), o.high(), o.low(), o.volume(), o.latestTradingDay(), o.previousClose(), o.change(), o.changePercent(), o.name(), d, o.industry(), o.sector(), o.marketCapitalization(), o.peRatio(), o.dividendYield(), o.week52High(), o.week52Low());
    }

    private void saveToDb(LocalDate n, StockDetailsDto d, LLMResponse l, ConvertAnalysisResult a, List<StockHistoryDto> h) {
        try { stockResponseRepository.save(new StockResponse(n, d, l, a, h)); }
        catch (Exception e) { log.error("DB Save Fail");
        }
    }

    private Response mapToResponse(StockResponse r) {
        return new Response(r.getStockDetailsDto(), r.getLlmResponse(), r.getSummaryStock(), r.getWeeklyHistory());
    }

    private BigDecimal safeGetBigDecimal(JsonNode node, String field) {
        return (node != null && node.hasNonNull(field)) ? new BigDecimal(node.get(field).asText()) : BigDecimal.ZERO;
    }
    private Long safeGetLong(JsonNode node, String field) {
        return (node != null && node.hasNonNull(field)) ? node.get(field).asLong() : 0L;
    }


    public String llmTest(){ return llmService.test(); }
    private StockDetailsDto updateStockDetailsWithLLMInfo(StockDetailsDto originalDto, String llmJson) {
        try {
            JsonNode node = objectMapper.readTree(llmJson);

            // LLM 결과에서 값 추출
            String sector = node.path("sector").asText(originalDto.sector());
            String industry = node.path("industry").asText(originalDto.industry());
            Long marketCap = safeGetLong(node, "marketCapitalization");
            BigDecimal peRatio = safeGetBigDecimal(node, "peRatio");
            BigDecimal dividendYield = safeGetBigDecimal(node, "dividendYield");
            BigDecimal week52High = safeGetBigDecimal(node, "week52High");
            BigDecimal week52Low = safeGetBigDecimal(node, "week52Low");

            if (marketCap == 0L && originalDto.marketCapitalization() != null && originalDto.marketCapitalization() != 0L) {
                marketCap = originalDto.marketCapitalization();
            }

            return new StockDetailsDto(
                originalDto.ticker(), originalDto.price(), originalDto.open(), originalDto.high(), originalDto.low(), originalDto.volume(),
                originalDto.latestTradingDay(), originalDto.previousClose(), originalDto.change(), originalDto.changePercent(),
                originalDto.name(), originalDto.description(), industry, sector,
                marketCap, peRatio, dividendYield, week52High, week52Low
            );
        } catch (Exception e) {
            log.warn("Failed to parse or update StockDetails with LLM JSON: {}", e.getMessage());
            return originalDto;
        }
    }
}
