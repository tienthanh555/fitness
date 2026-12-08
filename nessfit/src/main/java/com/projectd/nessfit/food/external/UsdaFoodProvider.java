package com.projectd.nessfit.food.external;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.projectd.nessfit.food.domain.FoodSourceProvider;

@Component
public class UsdaFoodProvider implements ExternalFoodProvider {
    private final ExternalFoodHttpClient httpClient;
    private final JsonMapper jsonMapper;
    private final String baseUrl;
    private final String apiKey;

    public UsdaFoodProvider(ExternalFoodHttpClient httpClient, JsonMapper jsonMapper,
            @Value("${app.food.external.usda.base-url:https://api.nal.usda.gov/fdc/v1}") String baseUrl,
            @Value("${app.food.external.usda.api-key:}") String apiKey) {
        this.httpClient = httpClient;
        this.jsonMapper = jsonMapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    @Override
    public FoodSourceProvider provider() { return FoodSourceProvider.USDA; }

    @Override
    public List<ExternalFoodItem> search(String query, String barcode, int page, int size) {
        ensureConfigured();
        URI uri = UriComponentsBuilder.fromUriString(baseUrl).path("/foods/search")
                .queryParam("api_key", apiKey)
                .queryParam("query", barcode == null || barcode.isBlank() ? query : barcode)
                .queryParam("pageNumber", page + 1)
                .queryParam("pageSize", size)
                .build().encode().toUri();
        JsonNode root = read(httpClient.get(uri, Map.of(), "USDA"));
        List<ExternalFoodItem> results = new ArrayList<>();
        for (JsonNode food : root.path("foods")) results.add(map(food));
        return results;
    }

    @Override
    public ExternalFoodItem get(String externalId) {
        ensureConfigured();
        URI uri = UriComponentsBuilder.fromUriString(baseUrl).path("/food/{id}")
                .queryParam("api_key", apiKey).buildAndExpand(externalId).encode().toUri();
        return map(read(httpClient.get(uri, Map.of(), "USDA")));
    }

    private void ensureConfigured() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalFoodProviderException("USDA API key is not configured");
        }
    }

    private ExternalFoodItem map(JsonNode food) {
        String id = text(food, "fdcId");
        String name = firstText(food, "description", "brandName", "brandOwner");
        JsonNode nutrients = food.path("foodNutrients");
        return new ExternalFoodItem(provider(), id, name,
                nutrient(nutrients, 1008, "energy"), nutrient(nutrients, 1003, "protein"),
                nutrient(nutrients, 1005, "carbohydrate"), nutrient(nutrients, 1004, "total lipid", "fat"),
                nutrient(nutrients, 1079, "fiber"), nutrient(nutrients, 2000, "sugars"),
                nutrient(nutrients, 1093, "sodium"),
                tags(food.path("allergens")),
                id == null ? null : "https://fdc.nal.usda.gov/food-details/" + id + "/nutrients",
                instant(food, "publicationDate"));
    }

    private BigDecimal nutrient(JsonNode nutrients, int id, String... names) {
        for (JsonNode item : nutrients) {
            JsonNode nested = item.path("nutrient");
            int itemId = item.path("nutrientId").asInt(item.path("nutrientNumber").asInt(nested.path("id").asInt(-1)));
            String itemName = firstText(item, "nutrientName", "name");
            if ((itemName == null || itemName.isBlank()) && nested.isObject()) itemName = text(nested, "name");
            String normalized = itemName == null ? "" : itemName.toLowerCase();
            boolean matched = itemId == id;
            for (String name : names) matched = matched || normalized.contains(name);
            if (matched) {
                BigDecimal amount = decimal(item, "value");
                if (amount == null) amount = decimal(item, "amount");
                return amount;
            }
        }
        return null;
    }

    private Instant instant(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null || value.isBlank()) return null;
        try { return LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant(); }
        catch (RuntimeException ignored) { return null; }
    }

    private List<String> tags(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return List.of();
        return java.util.Arrays.stream(node.asText().split(",|;"))
                .map(String::trim).filter(value -> !value.isBlank()).toList();
    }

    private JsonNode read(String body) {
        try { return jsonMapper.readTree(body); }
        catch (Exception exception) { throw new ExternalFoodProviderException("USDA returned invalid JSON", exception); }
    }

    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) return value.trim();
        }
        return null;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText(null);
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) return null;
        try { return value.isNumber() ? value.decimalValue() : new BigDecimal(value.asText()); }
        catch (RuntimeException ignored) { return null; }
    }
}
