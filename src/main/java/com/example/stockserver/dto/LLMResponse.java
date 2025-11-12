package com.example.stockserver.dto;

import java.util.List;

public class LLMResponse {
    public List<String> list;

    public LLMResponse() {
    }

    public LLMResponse(List<String> myList) {
        list=myList;
    }
}
