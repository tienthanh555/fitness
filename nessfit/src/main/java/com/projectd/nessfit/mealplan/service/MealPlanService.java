package com.projectd.nessfit.mealplan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projectd.nessfit.auth.domain.AppUser;
import com.projectd.nessfit.auth.repository.UserRepository;
import com.projectd.nessfit.common.exception.BadRequestException;
import com.projectd.nessfit.common.exception.ResourceNotFoundException;
import com.projectd.nessfit.food.domain.Food;
import com.projectd.nessfit.food.domain.MealType;
import com.projectd.nessfit.food.dto.FoodDiaryItemRequest;
import com.projectd.nessfit.food.dto.FoodDiaryItemResponse;
import com.projectd.nessfit.food.repository.FoodRepository;
import com.projectd.nessfit.food.service.FoodDiaryService;
import com.projectd.nessfit.health.domain.HealthProfile;
import com.projectd.nessfit.health.domain.NutritionTarget;
import com.projectd.nessfit.health.repository.HealthProfileRepository;
import com.projectd.nessfit.health.repository.NutritionTargetRepository;
import com.projectd.nessfit.mealplan.domain.MealPlan;
import com.projectd.nessfit.mealplan.domain.MealPlanDay;
import com.projectd.nessfit.mealplan.domain.MealPlanItem;
import com.projectd.nessfit.mealplan.domain.MealPlanMeal;
import com.projectd.nessfit.mealplan.domain.MealPlanStatus;
import com.projectd.nessfit.mealplan.dto.MealPlanAssistantRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanDayRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanDiaryRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanGenerateRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanItemRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanMealRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanMoveItemRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanRegenerateRequest;
import com.projectd.nessfit.mealplan.dto.MealPlanResponse;
import com.projectd.nessfit.mealplan.dto.MealPlanUpdateRequest;
import com.projectd.nessfit.mealplan.repository.MealPlanRepository;

@Service
public class MealPlanService {
    private final MealPlanRepository planRepository;
    private final FoodRepository foodRepository;
    private final NutritionTargetRepository targetRepository;
    private final HealthProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final MealPlanOptimizer optimizer;
    private final GeminiNarrativeService gemini;
    private final FoodDiaryService diaryService;

    public MealPlanService(MealPlanRepository planRepository, FoodRepository foodRepository,
            NutritionTargetRepository targetRepository, HealthProfileRepository profileRepository,
            UserRepository userRepository, MealPlanOptimizer optimizer, GeminiNarrativeService gemini,
            FoodDiaryService diaryService) {
        this.planRepository = planRepository;
        this.foodRepository = foodRepository;
        this.targetRepository = targetRepository;
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.optimizer = optimizer;
        this.gemini = gemini;
        this.diaryService = diaryService;
    }

    @Transactional(readOnly = true)
    public List<MealPlanResponse> list(UUID userId) {
        return planRepository.findAllByUserIdOrderByUpdatedAtDesc(userId).stream().map(MealPlanResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MealPlanResponse get(UUID userId, UUID planId) {
        return MealPlanResponse.from(findOwned(userId, planId));
    }

    @Transactional(readOnly = true)
    public MealPlanResponse current(UUID userId, LocalDate requestedDate) {
        MealPlan plan = planRepository.findByUserIdAndStatus(userId, MealPlanStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active meal plan found"));
        LocalDate date = requestedDate == null ? LocalDate.now() : requestedDate;
        long weeks = Math.floorDiv(ChronoUnit.DAYS.between(plan.getStartDate(), date), 7);
        return MealPlanResponse.from(plan, plan.getStartDate().plusWeeks(weeks));
    }

    @Transactional(readOnly = true)
    public String assistantSuggestions(UUID userId, UUID planId, MealPlanAssistantRequest request) {
        MealPlan plan = findOwned(userId, planId);
        MealPlanMeal meal = findMeal(plan, request.dayIndex(), request.mealType());
        String summary = meal.getItems().stream().map(item -> item.getFoodNameSnapshot() + " " + item.getQuantityGrams() + "g")
                .reduce((left, right) -> left + ", " + right).orElse("No items");
        return gemini.suggestReplacements(request.mealType() + ": " + summary);
    }

    @Transactional
    public MealPlanResponse generate(UUID userId, MealPlanGenerateRequest request) {
        NutritionTarget defaults = targetRepository.findByUserId(userId)
                .orElseThrow(() -> new BadRequestException("Complete onboarding before generating a meal plan"));
        int calories = request.calories() == null ? defaults.getCalories() : request.calories();
        BigDecimal protein = request.proteinGrams() == null ? defaults.getProteinGrams() : request.proteinGrams();
        BigDecimal carbohydrates = request.carbohydratesGrams() == null ? defaults.getCarbohydratesGrams() : request.carbohydratesGrams();
        BigDecimal fat = request.fatGrams() == null ? defaults.getFatGrams() : request.fatGrams();
        int breakfast = request.breakfastPercent() == null ? 30 : request.breakfastPercent();
        int lunch = request.lunchPercent() == null ? 40 : request.lunchPercent();
        int dinner = request.dinnerPercent() == null ? 30 : request.dinnerPercent();
        validatePercentages(breakfast, lunch, dinner);
        LocalDate startDate = request.startDate() == null ? defaultStartDate(userId) : request.startDate();
        List<Food> candidates = compatibleFoods(userId);
        MealPlan plan = new MealPlan(userId, startDate,
                normalizeName(request.name()), MealPlanStatus.DRAFT, calories, protein, carbohydrates, fat,
                breakfast, lunch, dinner, null);
        List<String> usage = new ArrayList<>();
        long seed = UUID.randomUUID().getMostSignificantBits();
        for (int index = 0; index < 7; index++) {
            LocalDate date = startDate.plusDays(index);
            MealPlanDay day = new MealPlanDay(index, date.getDayOfWeek());
            for (MealType mealType : MealType.values()) {
                int percent = percentFor(mealType, breakfast, lunch, dinner);
                int mealCalories = mealType == MealType.DINNER ? calories - round(calories * (breakfast + lunch) / 100.0)
                        : round(calories * percent / 100.0);
                BigDecimal mealProtein = protein.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal mealCarbohydrates = carbohydrates.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal mealFat = fat.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                MealPlanOptimizer.OptimizedMeal optimized = optimize(candidates, usage, mealCalories, mealProtein,
                        mealCarbohydrates, mealFat, seed + index * 31L + mealType.ordinal());
                MealPlanMeal meal = new MealPlanMeal(mealType, mealCalories, mealProtein, mealCarbohydrates, mealFat);
                addOptimizedItems(meal, optimized);
                optimized.portions().forEach(portion -> usage.add(portion.food().getName()));
                day.addMeal(meal);
            }
            plan.addDay(day);
        }
        String note = gemini.explain(planSummary(plan));
        plan.update(startDate, plan.getName(), MealPlanStatus.DRAFT, calories, protein, carbohydrates, fat,
                breakfast, lunch, dinner, note);
        return MealPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public MealPlanResponse update(UUID userId, UUID planId, MealPlanUpdateRequest request) {
        MealPlan plan = findOwned(userId, planId);
        validatePercentages(request.breakfastPercent(), request.lunchPercent(), request.dinnerPercent());
        plan.update(request.startDate(), request.name().trim(), request.status(), request.calories(), request.proteinGrams(),
                request.carbohydratesGrams(), request.fatGrams(), request.breakfastPercent(), request.lunchPercent(),
                request.dinnerPercent(), plan.getAssistantNote());
        plan.replaceDays(buildDays(userId, plan, request.days()));
        if (request.status() == MealPlanStatus.ACTIVE) archiveOtherActive(userId, planId);
        return MealPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public MealPlanResponse activate(UUID userId, UUID planId) {
        MealPlan plan = findOwned(userId, planId);
        archiveOtherActive(userId, planId);
        plan.update(plan.getStartDate(), plan.getName(), MealPlanStatus.ACTIVE, plan.getTargetCalories(),
                plan.getTargetProteinGrams(), plan.getTargetCarbohydratesGrams(), plan.getTargetFatGrams(),
                plan.getBreakfastPercent(), plan.getLunchPercent(), plan.getDinnerPercent(), plan.getAssistantNote());
        return MealPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public void archive(UUID userId, UUID planId) {
        MealPlan plan = findOwned(userId, planId);
        plan.update(plan.getStartDate(), plan.getName(), MealPlanStatus.ARCHIVED, plan.getTargetCalories(),
                plan.getTargetProteinGrams(), plan.getTargetCarbohydratesGrams(), plan.getTargetFatGrams(),
                plan.getBreakfastPercent(), plan.getLunchPercent(), plan.getDinnerPercent(), plan.getAssistantNote());
        planRepository.save(plan);
    }

    @Transactional
    public MealPlanResponse regenerate(UUID userId, UUID planId, MealPlanRegenerateRequest request) {
        MealPlan plan = findOwned(userId, planId);
        MealPlanMeal meal = plan.getDays().stream().filter(day -> day.getDayIndex() == request.dayIndex())
                .flatMap(day -> day.getMeals().stream()).filter(entry -> entry.getMealType() == request.mealType())
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Meal not found in plan"));
        List<String> usage = plan.getDays().stream().flatMap(day -> day.getMeals().stream())
                .filter(entry -> entry != meal).flatMap(entry -> entry.getItems().stream())
                .map(item -> item.getFoodNameSnapshot()).toList();
        MealPlanOptimizer.OptimizedMeal optimized = optimize(compatibleFoods(userId), usage, meal.getTargetCalories(),
                meal.getTargetProteinGrams(), meal.getTargetCarbohydratesGrams(), meal.getTargetFatGrams(), System.nanoTime());
        List<MealPlanItem> items = new ArrayList<>();
        for (int index = 0; index < optimized.portions().size(); index++) {
            MealPlanOptimizer.Portion portion = optimized.portions().get(index);
            items.add(new MealPlanItem(portion.food(), index, BigDecimal.valueOf(portion.grams())));
        }
        meal.replaceItems(items);
        return MealPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public MealPlanResponse moveItem(UUID userId, UUID planId, MealPlanMoveItemRequest request) {
        if (request.sourceDayIndex() == request.targetDayIndex() && request.sourceMealType() == request.targetMealType()) {
            throw new BadRequestException("The source and target meal must be different");
        }
        MealPlan plan = findOwned(userId, planId);
        MealPlanMeal source = findMeal(plan, request.sourceDayIndex(), request.sourceMealType());
        MealPlanMeal target = findMeal(plan, request.targetDayIndex(), request.targetMealType());
        MealPlanItem item = source.getItems().stream().filter(value -> value.getId().equals(request.itemId())).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Meal plan item not found"));
        source.removeItem(item);
        List<String> usage = plan.getDays().stream().flatMap(day -> day.getMeals().stream())
                .filter(meal -> meal != source && meal != target).flatMap(meal -> meal.getItems().stream())
                .map(MealPlanItem::getFoodNameSnapshot).toList();
        replaceWithOptimized(source, compatibleFoods(userId), usage);
        replaceWithPinnedAndOptimized(target, item, compatibleFoods(userId), usage);
        return MealPlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public List<FoodDiaryItemResponse> addDayToDiary(UUID userId, UUID planId, MealPlanDiaryRequest request) {
        MealPlan plan = findOwned(userId, planId);
        MealPlanDay day = plan.getDays().stream().filter(value -> value.getDayIndex() == request.dayIndex()).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Day not found in plan"));
        LocalDate logDate = request.logDate() == null ? LocalDate.now() : request.logDate();
        List<FoodDiaryItemResponse> added = new ArrayList<>();
        day.getMeals().forEach(meal -> meal.getItems().forEach(item -> added.add(diaryService.add(userId,
                new FoodDiaryItemRequest(item.getFood().getId(), logDate, meal.getMealType(), item.getQuantityGrams())))));
        return added;
    }

    private MealPlanMeal findMeal(MealPlan plan, int dayIndex, MealType mealType) {
        return plan.getDays().stream().filter(day -> day.getDayIndex() == dayIndex).flatMap(day -> day.getMeals().stream())
                .filter(meal -> meal.getMealType() == mealType).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found in plan"));
    }

    private void replaceWithOptimized(MealPlanMeal meal, List<Food> candidates, List<String> usage) {
        MealPlanOptimizer.OptimizedMeal optimized = optimize(candidates, usage, meal.getTargetCalories(),
                meal.getTargetProteinGrams(), meal.getTargetCarbohydratesGrams(), meal.getTargetFatGrams(), System.nanoTime());
        List<MealPlanItem> items = new ArrayList<>();
        for (int index = 0; index < optimized.portions().size(); index++) {
            MealPlanOptimizer.Portion portion = optimized.portions().get(index);
            items.add(new MealPlanItem(portion.food(), index, BigDecimal.valueOf(portion.grams())));
        }
        meal.replaceItems(items);
    }

    private void replaceWithPinnedAndOptimized(MealPlanMeal meal, MealPlanItem movedItem, List<Food> candidates,
            List<String> usage) {
        int remainingCalories = Math.max(1, meal.getTargetCalories() - movedItem.getCalories().intValue());
        BigDecimal remainingProtein = positiveRemainder(meal.getTargetProteinGrams(), movedItem.getProteinGrams());
        BigDecimal remainingCarbohydrates = positiveRemainder(meal.getTargetCarbohydratesGrams(), movedItem.getCarbohydratesGrams());
        BigDecimal remainingFat = positiveRemainder(meal.getTargetFatGrams(), movedItem.getFatGrams());
        MealPlanOptimizer.OptimizedMeal optimized = optimize(candidates, usage, remainingCalories, remainingProtein,
                remainingCarbohydrates, remainingFat, System.nanoTime());
        List<MealPlanItem> items = new ArrayList<>();
        items.add(new MealPlanItem(movedItem.getFood(), 0, movedItem.getQuantityGrams()));
        for (int index = 0; index < optimized.portions().size(); index++) {
            MealPlanOptimizer.Portion portion = optimized.portions().get(index);
            items.add(new MealPlanItem(portion.food(), index + 1, BigDecimal.valueOf(portion.grams())));
        }
        meal.replaceItems(items);
    }

    private BigDecimal positiveRemainder(BigDecimal target, BigDecimal used) {
        return target.subtract(used).max(BigDecimal.ONE);
    }

    private List<MealPlanDay> buildDays(UUID userId, MealPlan plan, List<MealPlanDayRequest> requests) {
        if (requests.size() != 7) throw new BadRequestException("A meal plan must contain seven days");
        Set<Integer> indexes = new HashSet<>();
        List<MealPlanDay> days = new ArrayList<>();
        for (MealPlanDayRequest request : requests) {
            if (!indexes.add(request.dayIndex())) throw new BadRequestException("Duplicate day index in meal plan");
            if (!request.dayOfWeek().equals(plan.getStartDate().plusDays(request.dayIndex()).getDayOfWeek())) {
                throw new BadRequestException("Day of week does not match start date and day index");
            }
            Set<MealType> mealTypes = new HashSet<>();
            MealPlanDay day = new MealPlanDay(request.dayIndex(), request.dayOfWeek());
            for (MealPlanMealRequest mealRequest : request.meals()) {
                if (!mealTypes.add(mealRequest.mealType())) throw new BadRequestException("Duplicate meal type in day");
                MealPlanMeal meal = new MealPlanMeal(mealRequest.mealType(), mealCalories(plan, mealRequest.mealType()),
                        mealMacro(plan.getTargetProteinGrams(), plan, mealRequest.mealType()),
                        mealMacro(plan.getTargetCarbohydratesGrams(), plan, mealRequest.mealType()),
                        mealMacro(plan.getTargetFatGrams(), plan, mealRequest.mealType()));
                Set<Integer> orders = new HashSet<>();
                for (int index = 0; index < mealRequest.items().size(); index++) {
                    MealPlanItemRequest itemRequest = mealRequest.items().get(index);
                    int order = itemRequest.displayOrder() == null ? index : itemRequest.displayOrder();
                    if (!orders.add(order)) throw new BadRequestException("Duplicate item order in meal");
                    Food food = activeFood(itemRequest.foodId());
                    rejectAllergy(userId, food);
                    meal.addItem(new MealPlanItem(food, order, itemRequest.quantityGrams()));
                }
                day.addMeal(meal);
            }
            if (!mealTypes.containsAll(Set.of(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER))) {
                throw new BadRequestException("Each day must contain breakfast, lunch and dinner");
            }
            days.add(day);
        }
        days.sort(Comparator.comparing(MealPlanDay::getDayIndex));
        return days;
    }

    private BigDecimal mealMacro(BigDecimal total, MealPlan plan, MealType type) {
        int percent = percentFor(type, plan.getBreakfastPercent(), plan.getLunchPercent(), plan.getDinnerPercent());
        return total.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private int mealCalories(MealPlan plan, MealType type) {
        if (type == MealType.DINNER) return plan.getTargetCalories() - round(plan.getTargetCalories()
                * (plan.getBreakfastPercent() + plan.getLunchPercent()) / 100.0);
        return round(plan.getTargetCalories() * percentFor(type, plan.getBreakfastPercent(), plan.getLunchPercent(), plan.getDinnerPercent()) / 100.0);
    }

    private MealPlanOptimizer.OptimizedMeal optimize(List<Food> candidates, List<String> usage, int calories,
            BigDecimal protein, BigDecimal carbohydrates, BigDecimal fat, long seed) {
        try {
            return optimizer.optimize(candidates, calories, protein, carbohydrates, fat, usage, seed);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException(exception.getMessage());
        }
    }

    private void addOptimizedItems(MealPlanMeal meal, MealPlanOptimizer.OptimizedMeal optimized) {
        for (int index = 0; index < optimized.portions().size(); index++) {
            MealPlanOptimizer.Portion portion = optimized.portions().get(index);
            meal.addItem(new MealPlanItem(portion.food(), index, BigDecimal.valueOf(portion.grams())));
        }
    }

    private List<Food> compatibleFoods(UUID userId) {
        List<String> allergies = profileRepository.findByUserId(userId).map(HealthProfile::getAllergies).orElse(List.of());
        return foodRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .filter(food -> allergies.stream().noneMatch(allergy -> matchesAllergy(food, allergy))).toList();
    }

    private boolean matchesAllergy(Food food, String allergy) {
        String token = allergy.toLowerCase();
        return food.getName().toLowerCase().contains(token)
                || food.getAllergenTags().stream().anyMatch(tag -> tag.contains(token) || token.contains(tag));
    }

    private void rejectAllergy(UUID userId, Food food) {
        HealthProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null && profile.getAllergies().stream().anyMatch(allergy -> matchesAllergy(food, allergy))) {
            throw new BadRequestException("Food " + food.getName() + " conflicts with an allergy in your profile");
        }
    }

    private Food activeFood(UUID id) {
        return foodRepository.findById(id).filter(Food::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Food is not available"));
    }

    private MealPlan findOwned(UUID userId, UUID planId) {
        return planRepository.findByIdAndUserId(planId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meal plan not found"));
    }

    private void archiveOtherActive(UUID userId, UUID exceptId) {
        planRepository.findByUserIdAndStatus(userId, MealPlanStatus.ACTIVE).filter(plan -> !plan.getId().equals(exceptId))
                .ifPresent(plan -> plan.update(plan.getStartDate(), plan.getName(), MealPlanStatus.ARCHIVED,
                        plan.getTargetCalories(), plan.getTargetProteinGrams(), plan.getTargetCarbohydratesGrams(),
                        plan.getTargetFatGrams(), plan.getBreakfastPercent(), plan.getLunchPercent(), plan.getDinnerPercent(),
                        plan.getAssistantNote()));
    }

    private LocalDate defaultStartDate(UUID userId) {
        AppUser user = userRepository.findById(userId).orElse(null);
        return user == null || user.getCreatedAt() == null ? LocalDate.now()
                : user.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
    }

    private String planSummary(MealPlan plan) {
        return plan.getDays().stream().flatMap(day -> day.getMeals().stream())
                .map(meal -> meal.getMealType() + ": " + meal.getItems().stream().map(item -> item.getFoodNameSnapshot()
                        + " " + item.getQuantityGrams() + "g").reduce((a, b) -> a + ", " + b).orElse(""))
                .reduce((a, b) -> a + "; " + b).orElse("");
    }

    private void validatePercentages(int breakfast, int lunch, int dinner) {
        if (breakfast <= 0 || lunch <= 0 || dinner <= 0 || breakfast + lunch + dinner != 100) {
            throw new BadRequestException("Meal percentages must be positive and add up to 100");
        }
    }

    private int percentFor(MealType type, int breakfast, int lunch, int dinner) {
        return type == MealType.BREAKFAST ? breakfast : type == MealType.LUNCH ? lunch : dinner;
    }

    private int round(double value) { return (int) Math.round(value); }
    private String normalizeName(String value) { return value == null || value.isBlank() ? "Weekly meal plan" : value.trim(); }
}
