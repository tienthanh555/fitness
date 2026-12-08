package com.projectd.nessfit.food.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.projectd.nessfit.common.exception.BadRequestException;
import com.projectd.nessfit.common.exception.ConflictException;
import com.projectd.nessfit.common.exception.ResourceNotFoundException;
import com.projectd.nessfit.food.domain.Food;
import com.projectd.nessfit.food.domain.FoodSourceProvider;
import com.projectd.nessfit.food.dto.ExternalFoodImportRequest;
import com.projectd.nessfit.food.dto.ExternalFoodReference;
import com.projectd.nessfit.food.dto.ExternalFoodSearchItem;
import com.projectd.nessfit.food.dto.ExternalFoodSearchResponse;
import com.projectd.nessfit.food.dto.FoodImportItemResponse;
import com.projectd.nessfit.food.dto.FoodImportResponse;
import com.projectd.nessfit.food.dto.FoodResponse;
import com.projectd.nessfit.food.external.ExternalFoodItem;
import com.projectd.nessfit.food.external.ExternalFoodProvider;
import com.projectd.nessfit.food.external.ExternalFoodProviderException;
import com.projectd.nessfit.food.repository.FoodRepository;

@Service
public class ExternalFoodService {
    private static final long CACHE_TTL_MILLIS = 60_000L;
    private final FoodRepository foodRepository;
    private final Map<FoodSourceProvider, ExternalFoodProvider> providers = new EnumMap<>(FoodSourceProvider.class);
    private final Map<String, CachedSearch> searchCache = new ConcurrentHashMap<>();

    public ExternalFoodService(FoodRepository foodRepository, List<ExternalFoodProvider> providerList) {
        this.foodRepository = foodRepository;
        providerList.forEach(provider -> providers.put(provider.provider(), provider));
    }

    public synchronized ExternalFoodSearchResponse search(String query, String barcode,
            FoodSourceProvider requestedProvider, int page, int size) {
        String normalizedQuery = query == null ? "" : query.trim();
        String normalizedBarcode = barcode == null ? "" : barcode.trim();
        if (normalizedQuery.isBlank() && normalizedBarcode.isBlank()) {
            throw new BadRequestException("Provide a food name or barcode to search");
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String cacheKey = String.join("|", String.valueOf(requestedProvider), normalizedQuery.toLowerCase(Locale.ROOT),
                normalizedBarcode, String.valueOf(safePage), String.valueOf(safeSize));
        CachedSearch cached = searchCache.get(cacheKey);
        if (cached == null || cached.expiresAt < System.currentTimeMillis()) {
            cached = loadSearch(normalizedQuery, normalizedBarcode, requestedProvider, safePage, safeSize);
            searchCache.put(cacheKey, cached);
        }
        List<ExternalFoodSearchItem> items = cached.items.stream().map(this::toSearchItem).toList();
        return new ExternalFoodSearchResponse(cached.provider.name(), cached.fallbackUsed, cached.totalElements, items);
    }

    public FoodImportResponse importFoods(ExternalFoodImportRequest request) {
        List<FoodImportItemResponse> results = new ArrayList<>();
        for (ExternalFoodReference reference : request.items()) results.add(importOne(reference));
        int imported = (int) results.stream().filter(item -> "IMPORTED".equals(item.status())).count();
        int alreadyImported = (int) results.stream().filter(item -> "ALREADY_IMPORTED".equals(item.status())).count();
        searchCache.clear();
        return new FoodImportResponse(results, imported, alreadyImported, results.size() - imported - alreadyImported);
    }

    private CachedSearch loadSearch(String query, String barcode, FoodSourceProvider requestedProvider, int page, int size) {
        if (requestedProvider == FoodSourceProvider.OPEN_FOOD_FACTS) {
            List<ExternalFoodItem> items = provider(FoodSourceProvider.OPEN_FOOD_FACTS).search(query, barcode, page, size);
            return new CachedSearch(FoodSourceProvider.OPEN_FOOD_FACTS, false, items.size(), items);
        }
        if (requestedProvider == FoodSourceProvider.USDA) {
            List<ExternalFoodItem> items = provider(FoodSourceProvider.USDA).search(query, barcode, page, size);
            return new CachedSearch(FoodSourceProvider.USDA, false, items.size(), items);
        }
        try {
            List<ExternalFoodItem> items = provider(FoodSourceProvider.USDA).search(query, barcode, page, size);
            if (!items.isEmpty()) return new CachedSearch(FoodSourceProvider.USDA, false, items.size(), items);
        } catch (ExternalFoodProviderException ignored) {
            // USDA is primary. Open Food Facts is the configured fallback.
        }
        List<ExternalFoodItem> fallback = provider(FoodSourceProvider.OPEN_FOOD_FACTS).search(query, barcode, page, size);
        return new CachedSearch(FoodSourceProvider.OPEN_FOOD_FACTS, true, fallback.size(), fallback);
    }

    private FoodImportItemResponse importOne(ExternalFoodReference reference) {
        if (reference.provider() == null || reference.provider() == FoodSourceProvider.INTERNAL) {
            return new FoodImportItemResponse(String.valueOf(reference.provider()), reference.externalId(), null,
                    "FAILED", "Only external providers can be imported", null);
        }
        try {
            ExternalFoodItem item = provider(reference.provider()).get(reference.externalId());
            if (item == null) return failed(reference, "The provider did not return this food");
            Duplicate duplicate = findDuplicate(item);
            if (duplicate != null) {
                return new FoodImportItemResponse(item.provider().name(), item.externalId(), item.name(),
                        "ALREADY_IMPORTED", "Already imported (" + duplicate.reason + ")", duplicate.food.getId());
            }
            String missing = missingRequiredData(item);
            if (missing != null) return failed(item, missing);
            Instant importedAt = Instant.now();
            Food food = new Food(normalizeName(item.name()), item.caloriesPer100g(), item.proteinPer100g(),
                    item.carbohydratesPer100g(), item.fatPer100g(), optional(item.fiberPer100g()),
                    optional(item.sugarPer100g()), optional(item.sodiumMgPer100g()), true);
            food.importFrom(food.getName(), item.caloriesPer100g(), item.proteinPer100g(),
                    item.carbohydratesPer100g(), item.fatPer100g(), optional(item.fiberPer100g()),
                    optional(item.sugarPer100g()), optional(item.sodiumMgPer100g()), true, item.provider(),
                    item.externalId(), item.sourceUrl(), item.sourceUpdatedAt(), importedAt, item.allergens());
            Food saved = foodRepository.save(food);
            return new FoodImportItemResponse(item.provider().name(), item.externalId(), item.name(), "IMPORTED",
                    "Food imported successfully", saved.getId());
        } catch (ExternalFoodProviderException exception) {
            return failed(reference, exception.getMessage());
        } catch (RuntimeException exception) {
            return failed(reference, "Import failed: " + exception.getMessage());
        }
    }

    private ExternalFoodSearchItem toSearchItem(ExternalFoodItem item) {
        Duplicate duplicate = findDuplicate(item);
        return new ExternalFoodSearchItem(item.provider().name(), item.externalId(), item.name(), item.caloriesPer100g(),
                item.proteinPer100g(), item.carbohydratesPer100g(), item.fatPer100g(), item.fiberPer100g(),
                item.sugarPer100g(), item.sodiumMgPer100g(), item.sourceUrl(), item.sourceUpdatedAt(),
                duplicate != null, duplicate == null ? null : duplicate.food.getId(), duplicate == null ? null : duplicate.reason);
    }

    private Duplicate findDuplicate(ExternalFoodItem item) {
        if (item.externalId() != null) {
            var byExternalId = foodRepository.findBySourceProviderAndExternalId(item.provider(), item.externalId());
            if (byExternalId.isPresent()) return new Duplicate(byExternalId.get(), "provider and external ID");
        }
        if (item.name() == null || item.name().isBlank()) return null;
        var byName = foodRepository.findByNameIgnoreCase(normalizeName(item.name()));
        if (byName.isPresent()) return new Duplicate(byName.get(), "normalized name");
        if (item.caloriesPer100g() != null && item.proteinPer100g() != null && item.carbohydratesPer100g() != null
                && item.fatPer100g() != null) {
            return foodRepository.findFirstByNameIgnoreCaseAndCaloriesPer100gAndProteinPer100gAndCarbohydratesPer100gAndFatPer100g(
                    normalizeName(item.name()), item.caloriesPer100g(), item.proteinPer100g(),
                    item.carbohydratesPer100g(), item.fatPer100g()).map(food -> new Duplicate(food, "name and nutrition values")).orElse(null);
        }
        return null;
    }

    private String missingRequiredData(ExternalFoodItem item) {
        List<String> missing = new ArrayList<>();
        if (item.name() == null || item.name().isBlank()) missing.add("name");
        if (item.caloriesPer100g() == null) missing.add("caloriesPer100g");
        if (item.proteinPer100g() == null) missing.add("proteinPer100g");
        if (item.carbohydratesPer100g() == null) missing.add("carbohydratesPer100g");
        if (item.fatPer100g() == null) missing.add("fatPer100g");
        return missing.isEmpty() ? null : "Missing required nutrition data: " + String.join(", ", missing);
    }

    private BigDecimal optional(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }

    private FoodImportItemResponse failed(ExternalFoodItem item, String message) {
        return new FoodImportItemResponse(item.provider().name(), item.externalId(), item.name(), "FAILED", message, null);
    }

    private FoodImportItemResponse failed(ExternalFoodReference reference, String message) {
        return new FoodImportItemResponse(reference.provider().name(), reference.externalId(), null, "FAILED", message, null);
    }

    public FoodResponse sync(UUID foodId) {
        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
        if (food.getSourceProvider() == FoodSourceProvider.INTERNAL || food.getExternalId() == null) {
            throw new BadRequestException("Only externally imported foods can be synchronized");
        }
        ExternalFoodItem item = provider(food.getSourceProvider()).get(food.getExternalId());
        if (item == null) throw new ExternalFoodProviderException("The provider did not return this food");
        String missing = missingRequiredData(item);
        if (missing != null) throw new BadRequestException(missing);
        foodRepository.findByNameIgnoreCase(normalizeName(item.name()))
                .filter(existing -> !existing.getId().equals(foodId))
                .ifPresent(existing -> { throw new ConflictException("Sync would create a duplicate food name"); });
        food.importFrom(normalizeName(item.name()), item.caloriesPer100g(), item.proteinPer100g(),
                item.carbohydratesPer100g(), item.fatPer100g(), optional(item.fiberPer100g()),
                optional(item.sugarPer100g()), optional(item.sodiumMgPer100g()), food.isActive(), item.provider(),
                item.externalId(), item.sourceUrl(), item.sourceUpdatedAt(), Instant.now(), item.allergens());
        return FoodResponse.from(foodRepository.save(food));
    }

    private ExternalFoodProvider provider(FoodSourceProvider sourceProvider) {
        ExternalFoodProvider provider = providers.get(sourceProvider);
        if (provider == null) throw new ExternalFoodProviderException(sourceProvider + " provider is not available");
        return provider;
    }

    private String normalizeName(String value) { return value.trim().replaceAll("\\s+", " "); }

    private record CachedSearch(FoodSourceProvider provider, boolean fallbackUsed, long totalElements,
            List<ExternalFoodItem> items, long expiresAt) {
        private CachedSearch(FoodSourceProvider provider, boolean fallbackUsed, long totalElements, List<ExternalFoodItem> items) {
            this(provider, fallbackUsed, totalElements, items, System.currentTimeMillis() + CACHE_TTL_MILLIS);
        }
    }

    private record Duplicate(Food food, String reason) { }
}
