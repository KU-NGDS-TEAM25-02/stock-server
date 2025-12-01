package com.example.stockserver;

import lombok.Builder.Default;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

//http://localhost:8080/read

@RestController
@RequiredArgsConstructor
public class GcsController {

    private final GcsService gcsService;

    @GetMapping("/test/read")
    public String readNvdaPrediction(@RequestParam(defaultValue=
        "gs://ssa-gcs/news_data/NVDA/Prediction Here's Where Nvidia Is Headed in 2026.txt" ) String request) {
        return gcsService.readNvidiaFile(request);
    }
}
