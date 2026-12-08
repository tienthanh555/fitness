package com.projectd.nessfit.mealplan.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.projectd.nessfit.mealplan.domain.MealPlan;
import com.projectd.nessfit.mealplan.domain.MealPlanStatus;

public interface MealPlanRepository extends JpaRepository<MealPlan, UUID> {
    @EntityGraph(attributePaths = {"days", "days.meals", "days.meals.items", "days.meals.items.food"})
    List<MealPlan> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"days", "days.meals", "days.meals.items", "days.meals.items.food"})
    Optional<MealPlan> findByIdAndUserId(UUID id, UUID userId);

    Optional<MealPlan> findByUserIdAndStatus(UUID userId, MealPlanStatus status);
}
