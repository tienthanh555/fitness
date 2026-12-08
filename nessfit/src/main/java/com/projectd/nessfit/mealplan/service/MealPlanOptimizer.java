package com.projectd.nessfit.mealplan.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.springframework.stereotype.Service;

import com.projectd.nessfit.food.domain.Food;

/** Deterministic nutrition optimizer. Gemini is intentionally not used for the numeric calculation. */
@Service
public class MealPlanOptimizer {
    public static final int MIN_GRAMS = 50;
    public static final int MAX_GRAMS = 500;
    public static final int STEP_GRAMS = 5;

    public OptimizedMeal optimize(List<Food> foods, int targetCalories, BigDecimal targetProtein,
            BigDecimal targetCarbohydrates, BigDecimal targetFat, List<String> weeklyUsage, long seed) {
        if (foods.isEmpty()) throw new IllegalArgumentException("No active food is compatible with the allergy profile");
        // Every active, allergy-compatible food is considered at the configured 5g granularity.
        List<Food> candidates = foods.stream().sorted(Comparator.comparing(Food::getName)).toList();
        Random random = new Random(seed);
        Choice best = null;
        for (int i = 0; i < candidates.size(); i++) {
            Food first = candidates.get(i);
            for (int grams = MIN_GRAMS; grams <= MAX_GRAMS; grams += STEP_GRAMS) {
                Choice choice = score(List.of(new Portion(first, grams)), targetCalories, targetProtein,
                        targetCarbohydrates, targetFat, weeklyUsage, random.nextDouble());
                best = better(best, choice);
            }
            for (int j = i + 1; j < candidates.size(); j++) {
                Food second = candidates.get(j);
                for (int firstGrams = MIN_GRAMS; firstGrams <= MAX_GRAMS; firstGrams += STEP_GRAMS) {
                    for (int secondGrams = MIN_GRAMS; secondGrams <= MAX_GRAMS; secondGrams += STEP_GRAMS) {
                        Choice choice = score(List.of(new Portion(first, firstGrams), new Portion(second, secondGrams)),
                                targetCalories, targetProtein, targetCarbohydrates, targetFat, weeklyUsage,
                                random.nextDouble());
                        best = better(best, choice);
                    }
                }
            }
        }
        if (best == null) throw new IllegalArgumentException("Unable to generate a meal from the active food database");
        return new OptimizedMeal(best.portions(), best.calories(), best.protein(), best.carbohydrates(), best.fat());
    }

    private Choice better(Choice current, Choice candidate) {
        return current == null || candidate.score() < current.score() ? candidate : current;
    }

    private Choice score(List<Portion> portions, int targetCalories, BigDecimal targetProtein,
            BigDecimal targetCarbohydrates, BigDecimal targetFat, List<String> weeklyUsage, double jitter) {
        double calories = 0, protein = 0, carbohydrates = 0, fat = 0, repeatPenalty = 0;
        for (Portion portion : portions) {
            double ratio = portion.grams() / 100.0;
            Food food = portion.food();
            calories += food.getCaloriesPer100g().doubleValue() * ratio;
            protein += food.getProteinPer100g().doubleValue() * ratio;
            carbohydrates += food.getCarbohydratesPer100g().doubleValue() * ratio;
            fat += food.getFatPer100g().doubleValue() * ratio;
            repeatPenalty += weeklyUsage.stream().filter(name -> name.equals(food.getName())).count() * 0.015;
        }
        double calorieDeviation = Math.abs(calories - targetCalories) / Math.max(1, targetCalories);
        double proteinDeviation = Math.abs(protein - targetProtein.doubleValue()) / Math.max(1, targetProtein.doubleValue());
        double carbohydrateDeviation = Math.abs(carbohydrates - targetCarbohydrates.doubleValue()) / Math.max(1, targetCarbohydrates.doubleValue());
        double fatDeviation = Math.abs(fat - targetFat.doubleValue()) / Math.max(1, targetFat.doubleValue());
        double proteinShortfall = Math.max(0, targetProtein.doubleValue() * .95 - protein)
                / Math.max(1, targetProtein.doubleValue());
        double score = calorieDeviation * .45 + proteinDeviation * .25 + carbohydrateDeviation * .15
                + fatDeviation * .15 + proteinShortfall * .8 + repeatPenalty + jitter * .002;
        return new Choice(portions, BigDecimal.valueOf(calories), BigDecimal.valueOf(protein),
                BigDecimal.valueOf(carbohydrates), BigDecimal.valueOf(fat), score);
    }

    public record Portion(Food food, int grams) { }
    public record OptimizedMeal(List<Portion> portions, BigDecimal calories, BigDecimal protein,
            BigDecimal carbohydrates, BigDecimal fat) { }
    private record Choice(List<Portion> portions, BigDecimal calories, BigDecimal protein,
            BigDecimal carbohydrates, BigDecimal fat, double score) { }
}
