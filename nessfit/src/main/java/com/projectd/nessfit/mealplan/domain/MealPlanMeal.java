package com.projectd.nessfit.mealplan.domain;

import java.math.BigDecimal;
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
import com.projectd.nessfit.food.domain.MealType;

@Entity
@Table(name = "meal_plan_meals")
public class MealPlanMeal extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MealPlanDay day;
    @Enumerated(EnumType.STRING) @Column(name = "meal_type", nullable = false, length = 20)
    private MealType mealType;
    @Column(name = "target_calories", nullable = false)
    private int targetCalories;
    @Column(name = "target_protein_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetProteinGrams;
    @Column(name = "target_carbohydrates_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetCarbohydratesGrams;
    @Column(name = "target_fat_grams", nullable = false, precision = 8, scale = 2)
    private BigDecimal targetFatGrams;
    @OneToMany(mappedBy = "meal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<MealPlanItem> items = new ArrayList<>();

    protected MealPlanMeal() { }
    public MealPlanMeal(MealType mealType, int targetCalories, BigDecimal targetProteinGrams,
            BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams) {
        this.mealType = mealType;
        this.targetCalories = targetCalories;
        this.targetProteinGrams = targetProteinGrams;
        this.targetCarbohydratesGrams = targetCarbohydratesGrams;
        this.targetFatGrams = targetFatGrams;
    }
    public void attachTo(MealPlanDay day) { this.day = day; }
    public void addItem(MealPlanItem item) { item.attachTo(this); items.add(item); }
    public void removeItem(MealPlanItem item) { items.remove(item); }
    public void replaceItems(List<MealPlanItem> newItems) { items.clear(); newItems.forEach(this::addItem); }
    public void updateTargets(int targetCalories, BigDecimal targetProteinGrams,
            BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams) {
        this.targetCalories = targetCalories;
        this.targetProteinGrams = targetProteinGrams;
        this.targetCarbohydratesGrams = targetCarbohydratesGrams;
        this.targetFatGrams = targetFatGrams;
    }
    public MealType getMealType() { return mealType; }
    public int getTargetCalories() { return targetCalories; }
    public BigDecimal getTargetProteinGrams() { return targetProteinGrams; }
    public BigDecimal getTargetCarbohydratesGrams() { return targetCarbohydratesGrams; }
    public BigDecimal getTargetFatGrams() { return targetFatGrams; }
    public List<MealPlanItem> getItems() { return items; }
}
