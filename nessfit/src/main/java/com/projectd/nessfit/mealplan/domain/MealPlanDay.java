package com.projectd.nessfit.mealplan.domain;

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
@Table(name = "meal_plan_days")
public class MealPlanDay extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MealPlan plan;
    @Column(name = "day_index", nullable = false)
    private int dayIndex;
    @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;
    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("mealType ASC")
    private List<MealPlanMeal> meals = new ArrayList<>();

    protected MealPlanDay() { }
    public MealPlanDay(int dayIndex, DayOfWeek dayOfWeek) { this.dayIndex = dayIndex; this.dayOfWeek = dayOfWeek; }
    public void attachTo(MealPlan plan) { this.plan = plan; }
    public void addMeal(MealPlanMeal meal) { meal.attachTo(this); meals.add(meal); }
    public int getDayIndex() { return dayIndex; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public List<MealPlanMeal> getMeals() { return meals; }
}
