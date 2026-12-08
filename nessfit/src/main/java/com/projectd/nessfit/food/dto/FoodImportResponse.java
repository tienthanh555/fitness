package com.projectd.nessfit.food.dto;

import java.util.List;

public record FoodImportResponse(
        List<FoodImportItemResponse> results,
        int importedCount,
        int alreadyImportedCount,
        int failedCount
) {
}
