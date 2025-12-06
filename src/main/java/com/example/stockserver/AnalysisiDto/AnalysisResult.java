package com.example.stockserver.AnalysisiDto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AnalysisResult {
    private String news_summarize;
    private String performance;
    private List<AnalysisItem> analysis;
    private String total;
}
