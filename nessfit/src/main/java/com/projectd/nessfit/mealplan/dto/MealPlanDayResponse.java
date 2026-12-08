package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import com.projectd.nessfit.mealplan.domain.MealPlanDay;

public record MealPlanDayResponse(
        int dayIndex, LocalDate date, DayOfWeek dayOfWeek, List<MealPlanMealResponse> meals,
        BigDecimal calories, BigDecimal proteinGrams, BigDecimal carbohydratesGrams, BigDecimal fatGrams
) {
    public static MealPlanDayResponse from(MealPlanDay day) {
        List<MealPlanMealResponse> meals = day.getMeals().stream().map(MealPlanMealResponse::from).toList();
        return new MealPlanDayResponse(day.getDayIndex(), null, day.getDayOfWeek(), meals,
                meals.stream().map(MealPlanMealResponse::calories).reduce(BigDecimal.ZERO, BigDecimal::add),
                meals.stream().map(MealPlanMealResponse::proteinGrams).reduce(BigDecimal.ZERO, BigDecimal::add),
                meals.stream().map(MealPlanMealResponse::carbohydratesGrams).reduce(BigDecimal.ZERO, BigDecimal::add),
                meals.stream().map(MealPlanMealResponse::fatGrams).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
