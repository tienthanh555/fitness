package com.projectd.nessfit.workout.controller;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projectd.nessfit.auth.dto.PageResponse;
import com.projectd.nessfit.common.response.ApiResponse;
import com.projectd.nessfit.workout.domain.Difficulty;
import com.projectd.nessfit.workout.domain.Equipment;
import com.projectd.nessfit.workout.domain.MuscleGroup;
import com.projectd.nessfit.workout.dto.ExerciseResponse;
import com.projectd.nessfit.workout.service.ExerciseService;

@RestController
@RequestMapping("/exercises")
public class ExerciseController {
    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) { this.exerciseService = exerciseService; }

    @GetMapping
    public ApiResponse<PageResponse<ExerciseResponse>> list(@RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(required = false) Equipment equipment,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(exerciseService.search(query, muscleGroup, equipment, difficulty, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ExerciseResponse> detail(@PathVariable UUID id) {
        return ApiResponse.success(exerciseService.getActive(id));
    }
}
