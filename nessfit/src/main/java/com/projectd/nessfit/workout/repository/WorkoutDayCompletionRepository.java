package com.projectd.nessfit.workout.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projectd.nessfit.workout.domain.WorkoutDayCompletion;

public interface WorkoutDayCompletionRepository extends JpaRepository<WorkoutDayCompletion, UUID> {
    Optional<WorkoutDayCompletion> findByUserIdAndPlanIdAndScheduledDate(UUID userId, UUID planId,
            LocalDate scheduledDate);
    List<WorkoutDayCompletion> findAllByUserIdAndScheduledDateBetweenOrderByScheduledDateAsc(UUID userId,
            LocalDate from, LocalDate to);
    List<WorkoutDayCompletion> findAllByUserIdOrderByScheduledDateDesc(UUID userId);
    List<WorkoutDayCompletion> findAllByOrderByScheduledDateDesc();
}
