package com.projectd.nessfit.mealplan.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.projectd.nessfit.common.persistence.BaseEntity;
import com.projectd.nessfit.food.domain.Food;

@Entity
@Table(name = "meal_plan_items")
public class MealPlanItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MealPlanMeal meal;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Food food;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
    @Column(name = "food_name_snapshot", nullable = false, length = 150)
    private String foodNameSnapshot;
    @Column(name = "quantity_grams", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityGrams;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal calories;
    @Column(name = "protein_grams", nullable = false, precision = 10, scale = 2) private BigDecimal proteinGrams;
    @Column(name = "carbohydrates_grams", nullable = false, precision = 10, scale = 2) private BigDecimal carbohydratesGrams;
    @Column(name = "fat_grams", nullable = false, precision = 10, scale = 2) private BigDecimal fatGrams;

    protected MealPlanItem() { }
    public MealPlanItem(Food food, int displayOrder, BigDecimal quantityGrams) { this.food = food; this.displayOrder = displayOrder; update(quantityGrams); }
    public void attachTo(MealPlanMeal meal) { this.meal = meal; }
    public void update(BigDecimal quantityGrams) {
        this.quantityGrams = quantityGrams;
        this.foodNameSnapshot = food.getName();
        BigDecimal ratio = quantityGrams.divide(BigDecimal.valueOf(100), 8, java.math.RoundingMode.HALF_UP);
        this.calories = food.getCaloriesPer100g().multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
        this.proteinGrams = food.getProteinPer100g().multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
        this.carbohydratesGrams = food.getCarbohydratesPer100g().multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
        this.fatGrams = food.getFatPer100g().multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
    }
    public Food getFood() { return food; }
    public int getDisplayOrder() { return displayOrder; }
    public String getFoodNameSnapshot() { return foodNameSnapshot; }
    public BigDecimal getQuantityGrams() { return quantityGrams; }
    public BigDecimal getCalories() { return calories; }
    public BigDecimal getProteinGrams() { return proteinGrams; }
    public BigDecimal getCarbohydratesGrams() { return carbohydratesGrams; }
    public BigDecimal getFatGrams() { return fatGrams; }
}
