package com.projectd.nessfit.workout.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projectd.nessfit.common.response.ApiResponse;
import com.projectd.nessfit.workout.dto.WorkoutCompletionResponse;
import com.projectd.nessfit.workout.dto.WorkoutPlanResponse;
import com.projectd.nessfit.workout.service.WorkoutCompletionService;
import com.projectd.nessfit.workout.service.WorkoutPlanService;

@RestController
@RequestMapping("/admin/workouts")
public class AdminWorkoutController {
    private final WorkoutPlanService planService;
    private final WorkoutCompletionService completionService;

    public AdminWorkoutController(WorkoutPlanService planService, WorkoutCompletionService completionService) {
        this.planService = planService;
        this.completionService = completionService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<WorkoutPlanResponse>> plans() {
        return ApiResponse.success(planService.adminList());
    }

    @GetMapping("/plans/{id}")
    public ApiResponse<WorkoutPlanResponse> plan(@PathVariable UUID id) {
        return ApiResponse.success(planService.adminGet(id));
    }

    @GetMapping("/history")
    public ApiResponse<List<WorkoutCompletionResponse>> history() {
        return ApiResponse.success(completionService.adminHistory());
    }
}
