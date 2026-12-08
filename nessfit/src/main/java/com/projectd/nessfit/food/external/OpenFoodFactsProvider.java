package com.projectd.nessfit.food.external;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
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
public class OpenFoodFactsProvider implements ExternalFoodProvider {
    private final ExternalFoodHttpClient httpClient;
    private final JsonMapper jsonMapper;
    private final String baseUrl;
    private final String userAgent;

    public OpenFoodFactsProvider(ExternalFoodHttpClient httpClient, JsonMapper jsonMapper,
            @Value("${app.food.external.open-food-facts.base-url:https://world.openfoodfacts.org}") String baseUrl,
            @Value("${app.food.external.open-food-facts.user-agent:NessFit/1.0}") String userAgent) {
        this.httpClient = httpClient;
        this.jsonMapper = jsonMapper;
        this.baseUrl = baseUrl;
        this.userAgent = userAgent;
    }

    @Override
    public FoodSourceProvider provider() { return FoodSourceProvider.OPEN_FOOD_FACTS; }

    @Override
    public List<ExternalFoodItem> search(String query, String barcode, int page, int size) {
        if (barcode != null && !barcode.isBlank()) {
            ExternalFoodItem item = get(barcode.trim());
            return item == null ? List.of() : List.of(item);
        }
        URI uri = UriComponentsBuilder.fromUriString(baseUrl).path("/api/v2/search")
                .queryParam("search_terms", query)
                .queryParam("page", page + 1)
                .queryParam("page_size", size)
                .queryParam("fields", "code,product_name,product_name_en,brands,nutriments,allergens_tags,url,last_modified_t")
                .build().encode().toUri();
        JsonNode root = read(httpClient.get(uri, Map.of("User-Agent", userAgent), "Open Food Facts"));
        List<ExternalFoodItem> results = new ArrayList<>();
        for (JsonNode product : root.path("products")) {
            ExternalFoodItem item = map(product);
            if (item.externalId() != null && item.name() != null) results.add(item);
        }
        return results;
    }

    @Override
    public ExternalFoodItem get(String externalId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl).path("/api/v2/product/{barcode}")
                .queryParam("fields", "code,product_name,product_name_en,brands,nutriments,allergens_tags,url,last_modified_t,status")
                .buildAndExpand(externalId).encode().toUri();
        JsonNode root = read(httpClient.get(uri, Map.of("User-Agent", userAgent), "Open Food Facts"));
        if (root.path("status").asInt(1) == 0 || root.path("product").isMissingNode()) return null;
        return map(root.path("product"));
    }

    private ExternalFoodItem map(JsonNode product) {
        String id = text(product, "code");
        String name = firstText(product, "product_name_en", "product_name", "brands");
        JsonNode nutrients = product.path("nutriments");
        BigDecimal energy = decimal(nutrients, "energy-kcal_100g");
        if (energy == null) {
            BigDecimal kilojoules = decimal(nutrients, "energy_100g");
            if (kilojoules != null) energy = kilojoules.divide(BigDecimal.valueOf(4.184), 2, java.math.RoundingMode.HALF_UP);
        }
        BigDecimal sodium = decimal(nutrients, "sodium_mg_100g");
        if (sodium == null) {
            BigDecimal sodiumGrams = decimal(nutrients, "sodium_100g");
            if (sodiumGrams != null) sodium = sodiumGrams.multiply(BigDecimal.valueOf(1000));
        }
        long modified = product.path("last_modified_t").asLong(0);
        return new ExternalFoodItem(provider(), id, name, energy,
                decimal(nutrients, "proteins_100g"), decimal(nutrients, "carbohydrates_100g"),
                decimal(nutrients, "fat_100g"), decimal(nutrients, "fiber_100g"),
                decimal(nutrients, "sugars_100g"), sodium, tags(product.path("allergens_tags")),
                firstText(product, "url") == null || firstText(product, "url").isBlank()
                        ? (id == null ? null : "https://world.openfoodfacts.org/product/" + id)
                        : firstText(product, "url"),
                modified <= 0 ? null : Instant.ofEpochSecond(modified));
    }

    private JsonNode read(String body) {
        try { return jsonMapper.readTree(body); }
        catch (Exception exception) { throw new ExternalFoodProviderException("Open Food Facts returned invalid JSON", exception); }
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

    private List<String> tags(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.isArray()) return List.of();
        List<String> values = new ArrayList<>();
        for (JsonNode item : node) {
            String value = item.asText("").replaceFirst("^[a-z]{2}:", "").replace('-', ' ').trim();
            if (!value.isBlank()) values.add(value);
        }
        return values;
    }
}
