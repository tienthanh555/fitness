package com.projectd.nessfit.workout.service;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projectd.nessfit.common.exception.BadRequestException;
import com.projectd.nessfit.common.exception.ResourceNotFoundException;
import com.projectd.nessfit.workout.domain.Exercise;
import com.projectd.nessfit.workout.domain.TrackingType;
import com.projectd.nessfit.workout.domain.WorkoutPlan;
import com.projectd.nessfit.workout.domain.WorkoutPlanDay;
import com.projectd.nessfit.workout.domain.WorkoutPlanExercise;
import com.projectd.nessfit.workout.domain.WorkoutPlanStatus;
import com.projectd.nessfit.workout.dto.WorkoutDayRequest;
import com.projectd.nessfit.workout.dto.WorkoutDayResponse;
import com.projectd.nessfit.workout.dto.WorkoutPlanExerciseRequest;
import com.projectd.nessfit.workout.dto.WorkoutPlanExerciseResponse;
import com.projectd.nessfit.workout.dto.WorkoutPlanRequest;
import com.projectd.nessfit.workout.dto.WorkoutPlanResponse;
import com.projectd.nessfit.workout.repository.ExerciseRepository;
import com.projectd.nessfit.workout.repository.WorkoutPlanRepository;

@Service
public class WorkoutPlanService {
    private final WorkoutPlanRepository planRepository;
    private final ExerciseRepository exerciseRepository;

    public WorkoutPlanService(WorkoutPlanRepository planRepository, ExerciseRepository exerciseRepository) {
        this.planRepository = planRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanResponse> list(UUID userId) {
        return planRepository.findAllByUserIdOrderByUpdatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkoutPlanResponse get(UUID userId, UUID planId) {
        return toResponse(findOwned(userId, planId));
    }

    @Transactional
    public WorkoutPlanResponse create(UUID userId, WorkoutPlanRequest request) {
        validateRequest(request);
        WorkoutPlan plan = new WorkoutPlan(userId, normalize(request.name()), request.goal().trim(), request.description(),
                request.status());
        plan.replaceDays(buildDays(request.days()));
        if (request.status() == WorkoutPlanStatus.ACTIVE) deactivateOtherActive(userId, null);
        return toResponse(planRepository.save(plan));
    }

    @Transactional
    public WorkoutPlanResponse update(UUID userId, UUID planId, WorkoutPlanRequest request) {
        validateRequest(request);
        WorkoutPlan plan = findOwned(userId, planId);
        plan.update(normalize(request.name()), request.goal().trim(), request.description(), request.status());
        plan.replaceDays(buildDays(request.days()));
        if (request.status() == WorkoutPlanStatus.ACTIVE) deactivateOtherActive(userId, planId);
        return toResponse(planRepository.save(plan));
    }

    @Transactional
    public WorkoutPlanResponse activate(UUID userId, UUID planId) {
        WorkoutPlan plan = findOwned(userId, planId);
        deactivateOtherActive(userId, planId);
        plan.update(plan.getName(), plan.getGoal(), plan.getDescription(), WorkoutPlanStatus.ACTIVE);
        return toResponse(planRepository.save(plan));
    }

    @Transactional
    public void deactivate(UUID userId, UUID planId) {
        WorkoutPlan plan = findOwned(userId, planId);
        plan.update(plan.getName(), plan.getGoal(), plan.getDescription(), WorkoutPlanStatus.INACTIVE);
        planRepository.save(plan);
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanResponse> adminList() {
        return planRepository.findAll(Sort.by(Sort.Direction.DESC, "updatedAt")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkoutPlanResponse adminGet(UUID planId) {
        return toResponse(planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found")));
    }

    @Transactional(readOnly = true)
    public WorkoutPlan findActiveEntity(UUID userId) {
        return planRepository.findByUserIdAndStatus(userId, WorkoutPlanStatus.ACTIVE).orElse(null);
    }

    private WorkoutPlan findOwned(UUID userId, UUID planId) {
        return planRepository.findByIdAndUserId(planId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found"));
    }

    private void deactivateOtherActive(UUID userId, UUID exceptId) {
        planRepository.findByUserIdAndStatus(userId, WorkoutPlanStatus.ACTIVE)
                .filter(plan -> exceptId == null || !plan.getId().equals(exceptId))
                .ifPresent(plan -> {
                    plan.update(plan.getName(), plan.getGoal(), plan.getDescription(), WorkoutPlanStatus.INACTIVE);
                    planRepository.save(plan);
                });
    }

    private List<WorkoutPlanDay> buildDays(List<WorkoutDayRequest> requests) {
        Set<DayOfWeek> seenDays = new HashSet<>();
        List<WorkoutPlanDay> days = new ArrayList<>();
        for (WorkoutDayRequest request : requests) {
            if (!seenDays.add(request.dayOfWeek())) {
                throw new BadRequestException("A workout plan cannot contain the same day twice");
            }
            List<WorkoutPlanExerciseRequest> entries = request.exercises() == null ? List.of() : request.exercises();
            if (request.restDay() && !entries.isEmpty()) {
                throw new BadRequestException("A rest day cannot contain exercises");
            }
            if (!request.restDay() && entries.isEmpty()) {
                throw new BadRequestException("A workout day must contain at least one exercise");
            }
            WorkoutPlanDay day = new WorkoutPlanDay(request.dayOfWeek(), request.restDay(), normalizeNullable(request.title()));
            for (int index = 0; index < entries.size(); index++) {
                WorkoutPlanExerciseRequest entry = entries.get(index);
                Exercise exercise = exerciseRepository.findById(entry.exerciseId()).filter(Exercise::isActive)
                        .orElseThrow(() -> new ResourceNotFoundException("Exercise is not available"));
                validateEntry(exercise, entry);
                day.addExercise(new WorkoutPlanExercise(exercise, index, entry.sets(), entry.reps(), entry.seconds()));
            }
            days.add(day);
        }
        days.sort(Comparator.comparing(day -> day.getDayOfWeek().getValue()));
        return days;
    }

    private void validateEntry(Exercise exercise, WorkoutPlanExerciseRequest entry) {
        if (exercise.getTrackingType() == TrackingType.REPS && (entry.reps() == null || entry.seconds() != null)) {
            throw new BadRequestException(exercise.getName() + " requires reps and does not accept seconds");
        }
        if (exercise.getTrackingType() == TrackingType.TIME && (entry.seconds() == null || entry.reps() != null)) {
            throw new BadRequestException(exercise.getName() + " requires seconds and does not accept reps");
        }
    }

    private void validateRequest(WorkoutPlanRequest request) {
        if (request.days().size() > 7) throw new BadRequestException("A workout plan can contain at most seven days");
    }

    private WorkoutPlanResponse toResponse(WorkoutPlan plan) {
        List<WorkoutDayResponse> days = plan.getDays().stream()
                .sorted(Comparator.comparing(day -> day.getDayOfWeek().getValue()))
                .map(day -> new WorkoutDayResponse(day.getDayOfWeek().name(), day.isRestDay(), day.getTitle(),
                        day.getExercises().stream().map(entry -> new WorkoutPlanExerciseResponse(entry.getId(),
                                entry.getExercise().getId(), entry.getExercise().getName(), entry.getExercise().getTrackingType().name(),
                                entry.getSets(), entry.getReps(), entry.getSeconds(), entry.getDisplayOrder(),
                                entry.getExercise().isActive())).toList()))
                .toList();
        return new WorkoutPlanResponse(plan.getId(), plan.getUserId(), plan.getName(), plan.getGoal(), plan.getDescription(),
                plan.getStatus().name(), days, plan.getCreatedAt(), plan.getUpdatedAt());
    }

    private String normalize(String value) { return value.trim().replaceAll("\\s+", " "); }
    private String normalizeNullable(String value) { return value == null ? null : normalize(value); }
}
