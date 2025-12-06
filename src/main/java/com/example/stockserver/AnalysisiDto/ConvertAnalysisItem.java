package com.example.stockserver.AnalysisiDto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConvertAnalysisItem {
    private String type;
    private String content;
    private List<String> reference;
}
