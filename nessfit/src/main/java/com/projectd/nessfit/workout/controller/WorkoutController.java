package com.projectd.nessfit.workout.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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
import com.projectd.nessfit.workout.dto.WorkoutCalendarDayResponse;
import com.projectd.nessfit.workout.dto.WorkoutCompletionRequest;
import com.projectd.nessfit.workout.dto.WorkoutCompletionResponse;
import com.projectd.nessfit.workout.dto.WorkoutPlanRequest;
import com.projectd.nessfit.workout.dto.WorkoutPlanResponse;
import com.projectd.nessfit.workout.service.WorkoutCompletionService;
import com.projectd.nessfit.workout.service.WorkoutPlanService;

@RestController
@RequestMapping("/workouts")
public class WorkoutController {
    private final WorkoutPlanService planService;
    private final WorkoutCompletionService completionService;

    public WorkoutController(WorkoutPlanService planService, WorkoutCompletionService completionService) {
        this.planService = planService;
        this.completionService = completionService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<WorkoutPlanResponse>> plans(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(planService.list(userId(jwt)));
    }

    @GetMapping("/plans/{id}")
    public ApiResponse<WorkoutPlanResponse> plan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.success(planService.get(userId(jwt), id));
    }

    @PostMapping("/plans")
    public ResponseEntity<ApiResponse<WorkoutPlanResponse>> createPlan(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WorkoutPlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(planService.create(userId(jwt), request)));
    }

    @PutMapping("/plans/{id}")
    public ApiResponse<WorkoutPlanResponse> updatePlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @Valid @RequestBody WorkoutPlanRequest request) {
        return ApiResponse.success(planService.update(userId(jwt), id, request));
    }

    @PatchMapping("/plans/{id}/activate")
    public ApiResponse<WorkoutPlanResponse> activatePlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ApiResponse.success(planService.activate(userId(jwt), id));
    }

    @DeleteMapping("/plans/{id}")
    public ApiResponse<Void> deactivatePlan(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        planService.deactivate(userId(jwt), id);
        return ApiResponse.success(null);
    }

    @GetMapping("/calendar")
    public ApiResponse<List<WorkoutCalendarDayResponse>> calendar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return ApiResponse.success(completionService.calendar(userId(jwt), from, to));
    }

    @PostMapping("/completions")
    public ResponseEntity<ApiResponse<WorkoutCompletionResponse>> complete(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WorkoutCompletionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(completionService.complete(userId(jwt), request.scheduledDate())));
    }

    @DeleteMapping("/completions/{date}")
    public ApiResponse<Void> uncomplete(@AuthenticationPrincipal Jwt jwt, @PathVariable LocalDate date) {
        completionService.uncomplete(userId(jwt), date);
        return ApiResponse.success(null);
    }

    @GetMapping("/history")
    public ApiResponse<List<WorkoutCompletionResponse>> history(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(completionService.history(userId(jwt)));
    }

    private UUID userId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
