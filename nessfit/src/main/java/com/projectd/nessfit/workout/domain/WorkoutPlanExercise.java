package com.projectd.nessfit.workout.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;

@Entity
@Table(name = "workout_plan_exercises")
public class WorkoutPlanExercise extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private WorkoutPlanDay planDay;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Exercise exercise;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(nullable = false)
    private int sets;
    private Integer reps;
    private Integer seconds;

    protected WorkoutPlanExercise() { }

    public WorkoutPlanExercise(Exercise exercise, int displayOrder, int sets, Integer reps, Integer seconds) {
        this.exercise = exercise;
        this.displayOrder = displayOrder;
        this.sets = sets;
        this.reps = reps;
        this.seconds = seconds;
    }

    public void attachTo(WorkoutPlanDay planDay) { this.planDay = planDay; }
    public Exercise getExercise() { return exercise; }
    public int getDisplayOrder() { return displayOrder; }
    public int getSets() { return sets; }
    public Integer getReps() { return reps; }
    public Integer getSeconds() { return seconds; }
}
