package com.projectd.nessfit.workout.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projectd.nessfit.workout.domain.WorkoutPlan;
import com.projectd.nessfit.workout.domain.WorkoutPlanStatus;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, UUID> {
    List<WorkoutPlan> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);
    Optional<WorkoutPlan> findByIdAndUserId(UUID id, UUID userId);
    Optional<WorkoutPlan> findByUserIdAndStatus(UUID userId, WorkoutPlanStatus status);
    List<WorkoutPlan> findAllByStatusOrderByUpdatedAtDesc(WorkoutPlanStatus status);
}
