package com.yourname.ledger.assistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class GroqLlmClient implements LlmClient {

    @Value("${app.groq.api-key:}")
    private String apiKey;

    @Value("${app.groq.model:openai/gpt-oss-120b}")
    private String model;

    @Value("${app.groq.base-url:https://api.groq.com/openai/v1/chat/completions}")
    private String baseUrl;

    private final WebClient http = WebClient.builder().build();

    @Override
    public String complete(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("LLM not configured (set GROQ_API_KEY)");
        }
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "You are a payments reconciliation assistant. Be concise: 2-3 sentences, plain English, no markdown."),
                        Map.of("role", "user", "content", prompt)),
                "temperature", 0.2,
                "max_tokens", 200);
        Map<?, ?> resp = http.post()
                .uri(baseUrl)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .block(Duration.ofSeconds(15));
        if (resp == null) throw new IllegalStateException("empty LLM response");
        var choices = (List<?>) resp.get("choices");
        if (choices == null || choices.isEmpty()) throw new IllegalStateException("no choices");
        var message = (Map<?, ?>) ((Map<?, ?>) choices.get(0)).get("message");
        Object content = message.get("content");
        return content == null ? "(no content)" : content.toString();
    }
}