package com.example.stockserver.AnalysisiDto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConvertAnalysisResult {
    private String news_summarize;
    private String performance;
    private List<ConvertAnalysisItem> analysis;
    private String total;
}
