package com.projectd.nessfit.workout.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import com.projectd.nessfit.auth.dto.PageResponse;
import com.projectd.nessfit.common.exception.BadRequestException;
import com.projectd.nessfit.common.exception.ConflictException;
import com.projectd.nessfit.common.exception.ResourceNotFoundException;
import com.projectd.nessfit.workout.domain.Difficulty;
import com.projectd.nessfit.workout.domain.Equipment;
import com.projectd.nessfit.workout.domain.Exercise;
import com.projectd.nessfit.workout.domain.MuscleGroup;
import com.projectd.nessfit.workout.domain.TrackingType;
import com.projectd.nessfit.workout.dto.ExerciseRequest;
import com.projectd.nessfit.workout.dto.ExerciseResponse;
import com.projectd.nessfit.workout.repository.ExerciseRepository;

@Service
public class ExerciseService {
    private final ExerciseRepository exerciseRepository;
    private final JsonMapper jsonMapper;

    public ExerciseService(ExerciseRepository exerciseRepository, JsonMapper jsonMapper) {
        this.exerciseRepository = exerciseRepository;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> search(String query, MuscleGroup muscleGroup, Equipment equipment,
            Difficulty difficulty, int page, int size) {
        var result = exerciseRepository.searchActive(query == null ? "" : query.trim(), muscleGroup, equipment,
                difficulty, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ExerciseResponse getActive(UUID id) {
        return toResponse(exerciseRepository.findById(id).filter(Exercise::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found")));
    }

    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> adminList(String query, int page, int size) {
        var result = exerciseRepository.findByNameContainingIgnoreCase(query == null ? "" : query.trim(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("name").ascending()));
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional
    public ExerciseResponse create(ExerciseRequest request) {
        String name = normalizeName(request.name());
        ensureNameAvailable(name, null);
        return toResponse(exerciseRepository.save(newExercise(name, request)));
    }

    @Transactional
    public ExerciseResponse update(UUID id, ExerciseRequest request) {
        Exercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        String name = normalizeName(request.name());
        ensureNameAvailable(name, id);
        exercise.update(name, request.muscleGroup(), request.equipment(), request.difficulty(), request.trackingType(),
                instructionsJson(request.instructions()), request.active() == null ? exercise.isActive() : request.active());
        return toResponse(exerciseRepository.save(exercise));
    }

    @Transactional
    public void deactivate(UUID id) {
        Exercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        exercise.update(exercise.getName(), exercise.getMuscleGroup(), exercise.getEquipment(), exercise.getDifficulty(),
                exercise.getTrackingType(), exercise.getInstructionsJson(), false);
        exerciseRepository.save(exercise);
    }

    @Transactional
    public List<ExerciseResponse> importExercises(List<ExerciseRequest> requests) {
        Set<String> names = new HashSet<>();
        for (ExerciseRequest request : requests) {
            String normalized = normalizeName(request.name()).toLowerCase(Locale.ROOT);
            if (!names.add(normalized)) {
                throw new ConflictException("Duplicate exercise name in import: " + request.name());
            }
            ensureNameAvailable(normalized, null);
        }
        return requests.stream().map(this::create).toList();
    }

    private Exercise newExercise(String name, ExerciseRequest request) {
        return new Exercise(name, request.muscleGroup(), request.equipment(), request.difficulty(), request.trackingType(),
                instructionsJson(request.instructions()), request.active() == null || request.active());
    }

    private void ensureNameAvailable(String name, UUID currentId) {
        exerciseRepository.findByNameIgnoreCase(name).filter(existing -> currentId == null || !existing.getId().equals(currentId))
                .ifPresent(existing -> { throw new ConflictException("An exercise with this name already exists"); });
    }

    private String instructionsJson(List<String> instructions) {
        try {
            return jsonMapper.writeValueAsString(instructions);
        } catch (Exception exception) {
            throw new BadRequestException("Exercise instructions are invalid");
        }
    }

    @SuppressWarnings("unchecked")
    private ExerciseResponse toResponse(Exercise exercise) {
        try {
            List<String> instructions = ((List<?>) jsonMapper.readValue(exercise.getInstructionsJson(), List.class)).stream()
                    .map(String::valueOf).toList();
            return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getMuscleGroup().name(),
                    exercise.getEquipment().name(), exercise.getDifficulty().name(), exercise.getTrackingType().name(),
                    instructions, exercise.isActive());
        } catch (Exception exception) {
            throw new BadRequestException("Stored exercise instructions are invalid");
        }
    }

    private String normalizeName(String name) { return name.trim().replaceAll("\\s+", " "); }
}
