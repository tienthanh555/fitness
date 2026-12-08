package com.projectd.nessfit.food.dto;

import java.util.List;

public record ExternalFoodSearchResponse(
        String provider,
        boolean fallbackUsed,
        long totalElements,
        List<ExternalFoodSearchItem> items
) {
}
