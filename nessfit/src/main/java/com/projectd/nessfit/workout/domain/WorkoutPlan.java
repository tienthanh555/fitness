package com.projectd.nessfit.workout.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;

@Entity
@Table(name = "workout_plans")
public class WorkoutPlan extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 100)
    private String goal;
    @Column(columnDefinition = "text")
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private WorkoutPlanStatus status;
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayOfWeek ASC")
    private List<WorkoutPlanDay> days = new ArrayList<>();

    protected WorkoutPlan() { }

    public WorkoutPlan(UUID userId, String name, String goal, String description, WorkoutPlanStatus status) {
        this.userId = userId;
        update(name, goal, description, status);
    }

    public void update(String name, String goal, String description, WorkoutPlanStatus status) {
        this.name = name;
        this.goal = goal;
        this.description = description;
        this.status = status;
    }

    public void replaceDays(List<WorkoutPlanDay> newDays) {
        days.clear();
        newDays.forEach(this::addDay);
    }

    public void addDay(WorkoutPlanDay day) {
        day.attachTo(this);
        days.add(day);
    }

    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public String getGoal() { return goal; }
    public String getDescription() { return description; }
    public WorkoutPlanStatus getStatus() { return status; }
    public List<WorkoutPlanDay> getDays() { return days; }
}
