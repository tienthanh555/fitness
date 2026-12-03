package com.projectd.nessfit.workout.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projectd.nessfit.auth.dto.MessageResponse;
import com.projectd.nessfit.auth.dto.PageResponse;
import com.projectd.nessfit.common.response.ApiResponse;
import com.projectd.nessfit.workout.dto.ExerciseRequest;
import com.projectd.nessfit.workout.dto.ExerciseResponse;
import com.projectd.nessfit.workout.service.ExerciseService;

@RestController
@RequestMapping("/admin/exercises")
public class AdminExerciseController {
    private final ExerciseService exerciseService;

    public AdminExerciseController(ExerciseService exerciseService) { this.exerciseService = exerciseService; }

    @GetMapping
    public ApiResponse<PageResponse<ExerciseResponse>> list(@RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(exerciseService.adminList(query, page, size));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ExerciseResponse>> create(@Valid @RequestBody ExerciseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(exerciseService.create(request)));
    }

    @PostMapping("/import")
    public ResponseEntity<ApiResponse<List<ExerciseResponse>>> importExercises(
            @Valid @RequestBody List<@Valid ExerciseRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(exerciseService.importExercises(requests)));
    }

    @PutMapping("/{id}")
    public ApiResponse<ExerciseResponse> update(@PathVariable UUID id, @Valid @RequestBody ExerciseRequest request) {
        return ApiResponse.success(exerciseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<MessageResponse> delete(@PathVariable UUID id) {
        exerciseService.deactivate(id);
        return ApiResponse.success(new MessageResponse("Exercise deactivated successfully"));
    }
}
