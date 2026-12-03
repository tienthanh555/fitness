package com.projectd.nessfit.workout.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;

@Entity
@Table(name = "workout_day_completions")
public class WorkoutDayCompletion extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "plan_id", nullable = false)
    private UUID planId;
    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;
    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected WorkoutDayCompletion() { }

    public WorkoutDayCompletion(UUID userId, UUID planId, LocalDate scheduledDate, Instant completedAt) {
        this.userId = userId;
        this.planId = planId;
        this.scheduledDate = scheduledDate;
        this.completedAt = completedAt;
    }

    public UUID getUserId() { return userId; }
    public UUID getPlanId() { return planId; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public Instant getCompletedAt() { return completedAt; }
}
