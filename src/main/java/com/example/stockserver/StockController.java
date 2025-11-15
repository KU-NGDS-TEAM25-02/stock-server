package com.example.stockserver;

import com.example.stockserver.dto.LLMResponse;
import com.example.stockserver.dto.Response;
import com.example.stockserver.dto.StockDetailsDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/{ticker}")
    public ResponseEntity<Response> getStock(@PathVariable String ticker) {
        Response stockInfo = stockService.getStockDetails(ticker.toUpperCase());
        return ResponseEntity.ok(stockInfo);
    }

    @GetMapping("/test")
    public ResponseEntity<String> test() {
        String a=stockService.llmTest();
        return ResponseEntity.ok(a);
    }


}
