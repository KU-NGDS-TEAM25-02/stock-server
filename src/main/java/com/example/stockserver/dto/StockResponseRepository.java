package com.example.stockserver.dto;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StockResponseRepository extends MongoRepository<StockResponse, String> {


    Optional<StockResponse> findByTickerAndLatestTradingDay(String ticker, LocalDate latestTradingDay);
}
