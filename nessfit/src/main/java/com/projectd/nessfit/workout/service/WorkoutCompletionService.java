package com.projectd.nessfit.workout.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projectd.nessfit.common.exception.BadRequestException;
import com.projectd.nessfit.common.exception.ResourceNotFoundException;
import com.projectd.nessfit.workout.domain.WorkoutDayCompletion;
import com.projectd.nessfit.workout.domain.WorkoutPlan;
import com.projectd.nessfit.workout.domain.WorkoutPlanDay;
import com.projectd.nessfit.workout.dto.WorkoutCalendarDayResponse;
import com.projectd.nessfit.workout.dto.WorkoutCompletionResponse;
import com.projectd.nessfit.workout.repository.WorkoutDayCompletionRepository;
import com.projectd.nessfit.workout.repository.WorkoutPlanRepository;

@Service
public class WorkoutCompletionService {
    private final WorkoutDayCompletionRepository completionRepository;
    private final WorkoutPlanRepository planRepository;
    private final WorkoutPlanService planService;

    public WorkoutCompletionService(WorkoutDayCompletionRepository completionRepository,
            WorkoutPlanRepository planRepository, WorkoutPlanService planService) {
        this.completionRepository = completionRepository;
        this.planRepository = planRepository;
        this.planService = planService;
    }

    @Transactional(readOnly = true)
    public List<WorkoutCalendarDayResponse> calendar(UUID userId, LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? start.withDayOfMonth(start.lengthOfMonth()) : to;
        validateRange(start, end);
        WorkoutPlan plan = planService.findActiveEntity(userId);
        Map<LocalDate, WorkoutDayCompletion> completions = new HashMap<>();
        if (plan != null) {
            completionRepository.findAllByUserIdAndScheduledDateBetweenOrderByScheduledDateAsc(userId, start, end)
                    .stream().filter(item -> item.getPlanId().equals(plan.getId()))
                    .forEach(item -> completions.put(item.getScheduledDate(), item));
        }

        List<WorkoutCalendarDayResponse> result = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            WorkoutPlanDay day = plan == null ? null : findDay(plan, date.getDayOfWeek());
            boolean restDay = day != null && day.isRestDay();
            boolean planned = day != null && !restDay;
            result.add(new WorkoutCalendarDayResponse(date, date.getDayOfWeek().name(), restDay, planned,
                    day == null ? null : day.getTitle(), plan == null ? null : plan.getId(),
                    completions.containsKey(date)));
        }
        return result;
    }

    @Transactional
    public WorkoutCompletionResponse complete(UUID userId, LocalDate date) {
        LocalDate scheduledDate = date == null ? LocalDate.now() : date;
        if (scheduledDate.isAfter(LocalDate.now())) throw new BadRequestException("A future workout cannot be completed");
        WorkoutPlan plan = requireActivePlan(userId);
        WorkoutPlanDay day = findDay(plan, scheduledDate.getDayOfWeek());
        if (day == null || day.isRestDay()) throw new BadRequestException("There is no workout scheduled for this date");
        WorkoutDayCompletion completion = completionRepository
                .findByUserIdAndPlanIdAndScheduledDate(userId, plan.getId(), scheduledDate)
                .orElseGet(() -> completionRepository.save(new WorkoutDayCompletion(userId, plan.getId(), scheduledDate, Instant.now())));
        return toResponse(completion, plan.getName());
    }

    @Transactional
    public void uncomplete(UUID userId, LocalDate date) {
        WorkoutPlan plan = requireActivePlan(userId);
        completionRepository.findByUserIdAndPlanIdAndScheduledDate(userId, plan.getId(), date)
                .ifPresent(completionRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<WorkoutCompletionResponse> history(UUID userId) {
        return completionRepository.findAllByUserIdOrderByScheduledDateDesc(userId).stream()
                .map(item -> toResponse(item, planRepository.findById(item.getPlanId()).map(WorkoutPlan::getName).orElse("Unavailable plan")))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WorkoutCompletionResponse> adminHistory() {
        return completionRepository.findAllByOrderByScheduledDateDesc().stream()
                .map(item -> toResponse(item, planRepository.findById(item.getPlanId()).map(WorkoutPlan::getName).orElse("Unavailable plan")))
                .toList();
    }

    private WorkoutPlan requireActivePlan(UUID userId) {
        WorkoutPlan plan = planService.findActiveEntity(userId);
        if (plan == null) throw new ResourceNotFoundException("No active workout plan found");
        return plan;
    }

    private WorkoutPlanDay findDay(WorkoutPlan plan, DayOfWeek dayOfWeek) {
        return plan.getDays().stream().filter(day -> day.getDayOfWeek() == dayOfWeek).findFirst().orElse(null);
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) throw new BadRequestException("Calendar start date cannot be after end date");
        if (ChronoUnit.DAYS.between(from, to) > 366) throw new BadRequestException("Calendar range cannot exceed one year");
    }

    private WorkoutCompletionResponse toResponse(WorkoutDayCompletion item, String planName) {
        return new WorkoutCompletionResponse(item.getId(), item.getPlanId(), planName, item.getScheduledDate(), item.getCompletedAt());
    }
}
