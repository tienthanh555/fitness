package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.projectd.nessfit.mealplan.domain.MealPlan;

public record MealPlanResponse(
        UUID id, String name, String status, LocalDate startDate, int targetCalories,
        BigDecimal targetProteinGrams, BigDecimal targetCarbohydratesGrams, BigDecimal targetFatGrams,
        int breakfastPercent, int lunchPercent, int dinnerPercent, String assistantNote,
        List<MealPlanDayResponse> days, boolean withinTolerance, String warning,
        java.time.Instant createdAt, java.time.Instant updatedAt
) {
    public static MealPlanResponse from(MealPlan plan) {
        return from(plan, plan.getStartDate());
    }

    public static MealPlanResponse from(MealPlan plan, LocalDate displayStartDate) {
        List<MealPlanDayResponse> days = plan.getDays().stream().map(day -> {
            MealPlanDayResponse response = MealPlanDayResponse.from(day);
            return new MealPlanDayResponse(response.dayIndex(), displayStartDate.plus(response.dayIndex(), ChronoUnit.DAYS),
                    response.dayOfWeek(), response.meals(), response.calories(), response.proteinGrams(),
                    response.carbohydratesGrams(), response.fatGrams());
        }).toList();
        boolean within = days.stream().flatMap(day -> day.meals().stream()).allMatch(MealPlanMealResponse::withinTolerance);
        return new MealPlanResponse(plan.getId(), plan.getName(), plan.getStatus().name(), displayStartDate, plan.getTargetCalories(),
                plan.getTargetProteinGrams(), plan.getTargetCarbohydratesGrams(), plan.getTargetFatGrams(), plan.getBreakfastPercent(),
                plan.getLunchPercent(), plan.getDinnerPercent(), plan.getAssistantNote(), days, within,
                within ? null : "One or more meals are outside the recommended nutrition tolerance.", plan.getCreatedAt(), plan.getUpdatedAt());
    }
}
