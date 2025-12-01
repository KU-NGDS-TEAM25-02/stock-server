package com.example.stockserver;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class GcsService {

    private final ApplicationContext applicationContext;

    public String readNvidiaFile(String filename) {
        String encodedPath = filename.replace(" ", "%20");

        Resource resource = applicationContext.getResource(encodedPath);

        try {
            if (!resource.exists()) {
                return "파일을 찾을 수 없습니다: " + filename;
            }
            String findTxt=StreamUtils.copyToString(
                resource.getInputStream(),
                StandardCharsets.UTF_8
            );
            return parse(findTxt);

        } catch (IOException e) {
            e.printStackTrace();
            return "파일 읽기 에러: " + e.getMessage();
        }
    }

    public String parse(String target){
        Optional<String> linkLine = target.lines()
            .filter(line -> line.trim().startsWith("Link :"))
            .findFirst();
        if (linkLine.isPresent()) {
            return linkLine.get().replace("Link :", "").trim();
        } else {
            return "링크 정보를 찾을 수 없습니다.";
        }
    }
}
