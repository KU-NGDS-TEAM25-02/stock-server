package com.example.stockserver;

import com.example.stockserver.AnalysisiDto.Analysis;
import com.example.stockserver.AnalysisiDto.AnalysisItem;
import com.example.stockserver.AnalysisiDto.AnalysisResult;
import com.example.stockserver.AnalysisiDto.ConvertAnalysisItem;
import com.example.stockserver.AnalysisiDto.ConvertAnalysisResult;
import com.example.stockserver.AnalysisiDto.TickerRequest;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.beans.factory.annotation.Value;

@Service
public class AnalysisService {

    private final WebClient webClient;
    private final GcsService gcsService;

    public AnalysisService(WebClient.Builder webClientBuilder,GcsService gcsService
    ,@Value("${analysis.service.base-url}") String baseUrl) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.gcsService=gcsService;
    }
    
    public ConvertAnalysisResult fetchAnalysis(String ticker) {
        TickerRequest requestBody = new TickerRequest(ticker);
        
        Analysis response = webClient.post()
            .uri("/analyze")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(Analysis.class)
            .block();


        return convertReference(response.getAnalysisResult());
    }

    private ConvertAnalysisResult convertReference(AnalysisResult rawResult){
        if (rawResult == null) {
            return null;
        }

        ConvertAnalysisResult result = new ConvertAnalysisResult();

        result.setNews_summarize(rawResult.getNews_summarize());
        result.setPerformance(rawResult.getPerformance());
        result.setTotal(rawResult.getTotal());

        if (rawResult.getAnalysis() != null) {
            List<ConvertAnalysisItem> convertedItems = rawResult.getAnalysis().stream()
                .map(this::convertItem)
                .collect(Collectors.toList());

            result.setAnalysis(convertedItems);
        } else {
            result.setAnalysis(Collections.emptyList());
        }

        return result;
    }

    private ConvertAnalysisItem convertItem(AnalysisItem rawItem) {
        ConvertAnalysisItem item = new ConvertAnalysisItem();

        item.setType(rawItem.getType());//이거 출력
        item.setContent(rawItem.getContent());//이거 출력

        if (rawItem.getReference() != null && !rawItem.getReference().isEmpty()) {
            String[] splitReferences = rawItem.getReference().split(",\\s*(?=gs://ssa-gcs)");
            List<String> referenceLinks = Arrays.stream(splitReferences)
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .map(gcsService::readFileUrl)
                .collect(Collectors.toList());

            item.setReference(referenceLinks);
        } else {
            item.setReference(Collections.emptyList());
        }
        return item;
    }
}
