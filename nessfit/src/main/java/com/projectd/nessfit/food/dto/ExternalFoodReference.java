package com.projectd.nessfit.food.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.projectd.nessfit.food.domain.FoodSourceProvider;

public record ExternalFoodReference(
        @NotNull FoodSourceProvider provider,
        @NotBlank @Size(max = 200) String externalId
) {
}
