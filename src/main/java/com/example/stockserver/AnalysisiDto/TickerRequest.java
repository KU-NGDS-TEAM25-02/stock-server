package com.example.stockserver.AnalysisiDto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TickerRequest{
    private String ticker;
    public TickerRequest() {
    }

    // 모든 필드 생성자 (선택)
    public TickerRequest(String ticker) {
        this.ticker = ticker;
    }
}
