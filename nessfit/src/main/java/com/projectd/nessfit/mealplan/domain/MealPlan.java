package com.projectd.nessfit.mealplan.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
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
@Table(name = "meal_plans")
public class MealPlan extends BaseEntity {
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(nullable = false, length = 150)
    private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private MealPlanStatus status;
    @Column(name = "target_calories", nullable = false)
    private int targetCalories;
    @Column(name = "target_protein_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetProteinGrams;
    @Column(name = "target_carbohydrates_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetCarbohydratesGrams;
    @Column(name = "target_fat_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetFatGrams;
    @Column(name = "breakfast_percent", nullable = false)
    private int breakfastPercent;
    @Column(name = "lunch_percent", nullable = false)
    private int lunchPercent;
    @Column(name = "dinner_percent", nullable = false)
    private int dinnerPercent;
    @Column(name = "assistant_note", columnDefinition = "text")
    private String assistantNote;
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayIndex ASC")
    private List<MealPlanDay> days = new ArrayList<>();

    protected MealPlan() { }

    public MealPlan(UUID userId, LocalDate startDate, String name, MealPlanStatus status, int targetCalories,
            BigDecimal targetProteinGrams, BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams,
            int breakfastPercent, int lunchPercent, int dinnerPercent, String assistantNote) {
        this.userId = userId;
        update(startDate, name, status, targetCalories, targetProteinGrams, targetCarbohydratesGrams,
                targetFatGrams, breakfastPercent, lunchPercent, dinnerPercent, assistantNote);
    }

    public void update(LocalDate startDate, String name, MealPlanStatus status, int targetCalories,
            BigDecimal targetProteinGrams, BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams,
            int breakfastPercent, int lunchPercent, int dinnerPercent, String assistantNote) {
        this.startDate = startDate;
        this.name = name;
        this.status = status;
        this.targetCalories = targetCalories;
        this.targetProteinGrams = targetProteinGrams;
        this.targetCarbohydratesGrams = targetCarbohydratesGrams;
        this.targetFatGrams = targetFatGrams;
        this.breakfastPercent = breakfastPercent;
        this.lunchPercent = lunchPercent;
        this.dinnerPercent = dinnerPercent;
        this.assistantNote = assistantNote;
    }

    public void addDay(MealPlanDay day) { day.attachTo(this); days.add(day); }
    public void replaceDays(List<MealPlanDay> newDays) { days.clear(); newDays.forEach(this::addDay); }
    public UUID getUserId() { return userId; }
    public LocalDate getStartDate() { return startDate; }
    public String getName() { return name; }
    public MealPlanStatus getStatus() { return status; }
    public int getTargetCalories() { return targetCalories; }
    public BigDecimal getTargetProteinGrams() { return targetProteinGrams; }
    public BigDecimal getTargetCarbohydratesGrams() { return targetCarbohydratesGrams; }
    public BigDecimal getTargetFatGrams() { return targetFatGrams; }
    public int getBreakfastPercent() { return breakfastPercent; }
    public int getLunchPercent() { return lunchPercent; }
    public int getDinnerPercent() { return dinnerPercent; }
    public String getAssistantNote() { return assistantNote; }
    public List<MealPlanDay> getDays() { return days; }
}
