package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.util.List;

import com.projectd.nessfit.food.domain.MealType;
import com.projectd.nessfit.mealplan.domain.MealPlanMeal;

public record MealPlanMealResponse(
        MealType mealType, int targetCalories, BigDecimal targetProteinGrams,
        BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams,
        BigDecimal calories, BigDecimal proteinGrams, BigDecimal carbohydratesGrams, BigDecimal fatGrams,
        boolean withinTolerance, String warning, List<MealPlanItemResponse> items
) {
    public static MealPlanMealResponse from(MealPlanMeal meal) {
        BigDecimal calories = meal.getItems().stream().map(item -> item.getCalories()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal protein = meal.getItems().stream().map(item -> item.getProteinGrams()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal carbs = meal.getItems().stream().map(item -> item.getCarbohydratesGrams()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal fat = meal.getItems().stream().map(item -> item.getFatGrams()).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean within = calories.compareTo(BigDecimal.valueOf(meal.getTargetCalories()).multiply(BigDecimal.valueOf(.95))) >= 0
                && calories.compareTo(BigDecimal.valueOf(meal.getTargetCalories()).multiply(BigDecimal.valueOf(1.05))) <= 0
                && protein.compareTo(meal.getTargetProteinGrams().multiply(BigDecimal.valueOf(.95))) >= 0;
        String warning = within ? null : "Nutrition is outside the recommended tolerance; review quantities before saving.";
        return new MealPlanMealResponse(meal.getMealType(), meal.getTargetCalories(), meal.getTargetProteinGrams(),
                meal.getTargetCarbohydratesGrams(), meal.getTargetFatGrams(), calories.setScale(2, java.math.RoundingMode.HALF_UP),
                protein.setScale(2, java.math.RoundingMode.HALF_UP), carbs.setScale(2, java.math.RoundingMode.HALF_UP),
                fat.setScale(2, java.math.RoundingMode.HALF_UP), within, warning,
                meal.getItems().stream().map(MealPlanItemResponse::from).toList());
    }
}
