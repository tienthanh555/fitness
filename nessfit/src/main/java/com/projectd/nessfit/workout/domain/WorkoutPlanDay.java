package com.projectd.nessfit.workout.domain;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;

@Entity
@Table(name = "workout_plan_days")
public class WorkoutPlanDay extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private WorkoutPlan plan;
    @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;
    @Column(name = "rest_day", nullable = false)
    private boolean restDay;
    @Column(length = 100)
    private String title;
    @OneToMany(mappedBy = "planDay", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<WorkoutPlanExercise> exercises = new ArrayList<>();

    protected WorkoutPlanDay() { }

    public WorkoutPlanDay(DayOfWeek dayOfWeek, boolean restDay, String title) {
        this.dayOfWeek = dayOfWeek;
        this.restDay = restDay;
        this.title = title;
    }

    public void attachTo(WorkoutPlan plan) { this.plan = plan; }
    public void addExercise(WorkoutPlanExercise exercise) {
        exercise.attachTo(this);
        exercises.add(exercise);
    }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public boolean isRestDay() { return restDay; }
    public String getTitle() { return title; }
    public List<WorkoutPlanExercise> getExercises() { return exercises; }
}
