package com.projectd.nessfit.food.dto;

import java.util.UUID;

public record FoodImportItemResponse(
        String provider,
        String externalId,
        String name,
        String status,
        String message,
        UUID foodId
) {
}
