package com.example.stockserver;

import com.example.stockserver.dto.LLMResponse;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.vertexai.gemini.VertexAiGeminiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class LLMService {

    private final VertexAiGeminiChatModel chatModel;

    @Autowired
    public LLMService(VertexAiGeminiChatModel chatModel) {
        this.chatModel = chatModel;
    }

    private final String format = """
     다음 문장에서 중요하다 생각되는 키워드를 뽑아줘.
     키워드를 뽑아서 다음과 같은 예시로 반환해줘
     성전된 키워드가 아래것들이라면
     Abf
     bddfa
     Ksda
     fdsa
     
     반환 예는 
     Abf,bddfa,Ksda,fdsa
     이야
     
     키워드는 5개 이하를 선정해줘
     """;

    private final String format1 = """
     다음 문장을 한글로 번역을 해줘, 줄바꿈 이런거 하지 말아줘
     """;


    public LLMResponse convertDescription(String description){
        SystemMessage systemMessage = new SystemMessage(format);
        UserMessage userMessage = new UserMessage(description);

        Prompt prompt = new Prompt(List.of(systemMessage, userMessage));
        ChatResponse response = chatModel.call(prompt);
        String answer = response.getResult().getOutput().getText();
        List<String> myList = Arrays.stream(answer.split(","))
            .map(String::trim)
            .collect(Collectors.toList());
        return new LLMResponse(myList);
    }

    public String convertToKR(String description){
        SystemMessage systemMessage = new SystemMessage(format1);
        UserMessage userMessage = new UserMessage(description);
        Prompt prompt = new Prompt(List.of(systemMessage, userMessage));
        ChatResponse response = chatModel.call(prompt);
        return response.getResult().getOutput().getText();
    }

    public String test(){
        String testFormat= "감자랑 고두마중 뭐가 더 인기 있을까?";
        Prompt prompt = new Prompt(testFormat);
        ChatResponse response = chatModel.call(prompt);
        String answer = response.getResult().getOutput().getText();
        return answer;
    }

}
