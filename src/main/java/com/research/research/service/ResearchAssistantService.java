package com.research.research.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.research.research.GeminiResponse;
import com.research.research.ResearchRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
public class ResearchAssistantService {

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ResearchAssistantService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder
                .defaultHeader("Content-Type", "application/json")
                .build();
        this.objectMapper = objectMapper;
    }

    public String processContent(ResearchRequest request) {
        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        try {
            String response = webClient.post()
                    .uri(geminiApiUrl + "?key=" + geminiApiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(),
                            clientResponse -> clientResponse.bodyToMono(String.class)
                                    .map(body -> new RuntimeException("Gemini API error: " + body)))
                    .bodyToMono(String.class)
                    .block();

            return extractTextFromResponse(response);
        } catch (Exception e) {
            return "Error calling Gemini API: " + e.getMessage();
        }
    }

    private String extractTextFromResponse(String response) {
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);
            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                var firstCandidate = geminiResponse.getCandidates().get(0);
                if (firstCandidate.getContent() != null &&
                        firstCandidate.getContent().getParts() != null &&
                        !firstCandidate.getContent().getParts().isEmpty()) {
                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
        } catch (Exception e) {
            return "Error parsing response: " + e.getMessage();
        }
        return "No content found.";
    }

    private String buildPrompt(ResearchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }

        String operation = request.getOperation();
        String content = request.getContent();

        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException("Operation cannot be null or empty");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Content cannot be null or empty");
        }

        StringBuilder prompt = new StringBuilder();
        switch (operation) {
            case "summarise" -> prompt.append("Summarize in detail the following text clearly :\n\n");
            case "suggest" -> prompt.append("Based on the following content, suggest related research topics and further readings. Use clear headings and bullet points:\n\n");
            default -> throw new IllegalArgumentException("Unknown operation: " + operation);
        }

        prompt.append(content);
        return prompt.toString();
    }
}
