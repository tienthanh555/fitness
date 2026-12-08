package com.projectd.nessfit.food.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record ExternalFoodImportRequest(
        @NotEmpty @Size(max = 50) List<@Valid ExternalFoodReference> items
) {
}
