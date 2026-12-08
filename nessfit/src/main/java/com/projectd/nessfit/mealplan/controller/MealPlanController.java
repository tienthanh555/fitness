package com.projectd.nessfit.mealplan.controller;

import java.util.List;
import java.util.UUID;
import java.time.LocalDate;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projectd.nessfit.common.response.ApiResponse;
import com.projectd.nessfit.mealplan.dto.MealPlanGenerateRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanAssistantRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanDiaryRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanMoveItemRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanRegenerateRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanResponse;
import com.projectd.nessfit.mealplan.dto.MealPlanUpdateRequest;
import com.projectd.nessfit.food.dto.FoodDiaryItemResponse;
import com.projectd.nessfit.mealplan.service.MealPlanService;

@RestController
@RequestMapping("/meal-plans")
public class MealPlanController {
    private final MealPlanService mealPlanService;

    public MealPlanController(MealPlanService mealPlanService) { this.mealPlanService = mealPlanService; }

    @GetMapping
    public ApiResponse<List<MealPlanResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(mealPlanService.list(userId(jwt)));
    }

    @GetMapping("/current")
    public ApiResponse<MealPlanResponse> current(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) LocalDate date) {
        return ApiResponse.success(mealPlanService.current(userId(jwt), date));
    }

    @GetMapping("/{id}")
    public ApiResponse<MealPlanResponse> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.success(mealPlanService.get(userId(jwt), id));
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<MealPlanResponse>> generate(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MealPlanGenerateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(mealPlanService.generate(userId(jwt), request)));
    }

    @PutMapping("/{id}")
    public ApiResponse<MealPlanResponse> update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MealPlanUpdateRequest request) {
        return ApiResponse.success(mealPlanService.update(userId(jwt), id, request));
    }

    @PatchMapping("/{id}/activate")
    public ApiResponse<MealPlanResponse> activate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.success(mealPlanService.activate(userId(jwt), id));
    }

    @PostMapping("/{id}/regenerate")
    public ApiResponse<MealPlanResponse> regenerate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MealPlanRegenerateRequest request) {
        return ApiResponse.success(mealPlanService.regenerate(userId(jwt), id, request));
    }

    @PostMapping("/{id}/move-item")
    public ApiResponse<MealPlanResponse> moveItem(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MealPlanMoveItemRequest request) {
        return ApiResponse.success(mealPlanService.moveItem(userId(jwt), id, request));
    }

    @PostMapping("/{id}/diary")
    public ApiResponse<List<FoodDiaryItemResponse>> addDayToDiary(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MealPlanDiaryRequest request) {
        return ApiResponse.success(mealPlanService.addDayToDiary(userId(jwt), id, request));
    }

    @PostMapping("/{id}/assistant-suggestions")
    public ApiResponse<String> assistantSuggestions(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody MealPlanAssistantRequest request) {
        return ApiResponse.success(mealPlanService.assistantSuggestions(userId(jwt), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> archive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        mealPlanService.archive(userId(jwt), id);
        return ApiResponse.success(null);
    }

    private UUID userId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
