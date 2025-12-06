package com.example.stockserver.AnalysisiDto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Analysis {
    private String ticker;

    @JsonProperty("result")
    private AnalysisResult analysisResult;
}
