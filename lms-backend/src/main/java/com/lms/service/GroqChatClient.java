package com.lms.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
@SuppressWarnings({"unchecked", "rawtypes", "null"})
public class GroqChatClient {

    @Value("${app.groq.api-url:https://api.groq.com/openai/v1/chat/completions}")
    private String groqApiUrl;

    @Value("${app.groq.api-key:}")
    private String groqApiKey;

    @Value("${app.groq.model:openai/gpt-oss-120b}")
    private String groqModel;

    private final RestTemplate restTemplate = createRestTemplate();

    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(30_000);
        return new RestTemplate(factory);
    }

    public boolean isConfigured() {
        return groqApiKey != null && !groqApiKey.isBlank() && !groqApiKey.equals("YOUR_GROQ_API_KEY");
    }

    public String chat(String systemPrompt, String userMessage, List<Map<String, String>> conversationHistory) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));

        if (conversationHistory != null) {
            int start = Math.max(0, conversationHistory.size() - 6);
            for (Map<String, String> msg : conversationHistory.subList(start, conversationHistory.size())) {
                String role = msg.get("role");
                String content = msg.get("content");
                if (role != null && content != null && (role.equals("user") || role.equals("assistant"))) {
                    messages.add(Map.of("role", role, "content", content));
                }
            }
        }

        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", groqModel);
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.3);
        requestBody.put("top_p", 0.9);
        requestBody.put("max_tokens", 1024);

        String cleanKey = groqApiKey.trim();
        if (cleanKey.startsWith("Bearer ")) {
            cleanKey = cleanKey.substring(7).trim();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("User-Agent", "LMS-Backend/1.0");
        headers.setBearerAuth(cleanKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(groqApiUrl, entity, Map.class);
            if (response.getBody() != null && response.getBody().containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    return (String) message.get("content");
                }
            }
            throw new RuntimeException("Unexpected response from Groq API");
        } catch (RestClientResponseException e) {
            log.error("Groq API HTTP Error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Groq API error: " + e.getResponseBodyAsString(), e);
        }
    }
}
