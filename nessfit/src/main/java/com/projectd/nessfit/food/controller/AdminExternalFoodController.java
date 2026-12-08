package com.projectd.nessfit.food.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projectd.nessfit.common.response.ApiResponse;
import com.projectd.nessfit.food.domain.FoodSourceProvider;
import com.projectd.nessfit.food.dto.ExternalFoodImportRequest;
import com.projectd.nessfit.food.dto.ExternalFoodSearchResponse;
import com.projectd.nessfit.food.dto.FoodImportResponse;
import com.projectd.nessfit.food.dto.FoodResponse;
import com.projectd.nessfit.food.service.ExternalFoodService;

@RestController
@RequestMapping("/admin/foods")
public class AdminExternalFoodController {
    private final ExternalFoodService externalFoodService;

    public AdminExternalFoodController(ExternalFoodService externalFoodService) {
        this.externalFoodService = externalFoodService;
    }

    @GetMapping("/external/search")
    public ApiResponse<ExternalFoodSearchResponse> search(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) String barcode,
            @RequestParam(required = false) FoodSourceProvider provider,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(externalFoodService.search(query, barcode, provider, page, size));
    }

    @PostMapping("/import")
    public ResponseEntity<ApiResponse<FoodImportResponse>> importFoods(
            @Valid @RequestBody ExternalFoodImportRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.success(externalFoodService.importFoods(request)));
    }

    @PostMapping("/{id}/sync")
    public ApiResponse<FoodResponse> sync(@PathVariable java.util.UUID id) {
        return ApiResponse.success(externalFoodService.sync(id));
    }
}
