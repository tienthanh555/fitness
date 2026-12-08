package com.projectd.nessfit.mealplan.service;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Optional assistant layer. It may explain a numeric plan, but it never chooses quantities. */
@Service
public class GeminiNarrativeService {
    private final RestClient restClient = RestClient.create();
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiNarrativeService(@Value("${app.ai.gemini.api-key:}") String apiKey,
            @Value("${app.ai.gemini.model:gemini-2.0-flash}") String model,
            @Value("${app.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl) {
        this.objectMapper = new ObjectMapper();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
    }

    public String explain(String planSummary) {
        if (apiKey.isBlank()) return null;
        try {
            Map<String, Object> body = Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text",
                    "Explain this meal plan in concise English. Do not change any numbers, foods, or quantities. "
                            + "Mention that the optimizer calculated the nutrition. Plan:\n" + planSummary)))));
            String response = restClient.post()
                    .uri(baseUrl + "/models/" + model + ":generateContent?key=" + apiKey)
                    .body(body)
                    .retrieve().body(String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            return text.isTextual() ? text.asText() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    public String suggestReplacements(String mealSummary) {
        if (apiKey.isBlank()) return "Gemini assistant is not configured. The numeric optimizer remains available.";
        try {
            Map<String, Object> body = Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text",
                    "Suggest three English food replacement ideas for this meal. Do not invent nutrition numbers "
                            + "and do not prescribe quantities; the NessFit optimizer will validate all choices. Meal:\n"
                            + mealSummary)))));
            String response = restClient.post()
                    .uri(baseUrl + "/models/" + model + ":generateContent?key=" + apiKey)
                    .body(body).retrieve().body(String.class);
            JsonNode text = objectMapper.readTree(response).path("candidates").path(0).path("content").path("parts").path(0).path("text");
            return text.isTextual() ? text.asText() : "No assistant suggestions available.";
        } catch (Exception ignored) {
            return "Assistant suggestions are temporarily unavailable.";
        }
    }
}
