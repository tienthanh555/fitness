import { apiClient } from "@/api/client";
import type { ApiEnvelope, AuthSession, AuthUserPayload } from "@/api/client";
import type { FoodSearchResult } from "@/types";
import type { AxiosResponse } from "axios";

const unwrap = <T>(response: AxiosResponse<ApiEnvelope<T>>) =>
  response.data.data;
export type AuthUser = AuthUserPayload;
export interface UserPage {
  content: AuthUser[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export const authService = {
  login: (payload: { email: string; password: string }) =>
    apiClient
      .post<ApiEnvelope<AuthSession>>("/auth/login", payload)
      .then(unwrap),
  register: (payload: { fullName: string; email: string; password: string }) =>
    apiClient
      .post<ApiEnvelope<AuthSession>>("/auth/register", payload)
      .then(unwrap),
  refresh: () =>
    apiClient.post<ApiEnvelope<AuthSession>>("/auth/refresh").then(unwrap),
  logout: () =>
    apiClient
      .post<ApiEnvelope<{ message: string }>>("/auth/logout")
      .then(unwrap),
  logoutAll: () =>
    apiClient
      .post<ApiEnvelope<{ message: string }>>("/auth/logout-all")
      .then(unwrap),
  forgotPassword: (email: string) =>
    apiClient
      .post<
        ApiEnvelope<{ message: string }>
      >("/auth/forgot-password", { email })
      .then(unwrap),
};
let restorePromise: Promise<AuthSession> | undefined;
export function restoreAuthSession() {
  if (!restorePromise) restorePromise = authService.refresh();
  return restorePromise;
}

export const userService = {
  profile: () => apiClient.get<ApiEnvelope<AuthUser>>("/users/me").then(unwrap),
  update: (payload: { fullName: string; email: string }) =>
    apiClient.put<ApiEnvelope<AuthUser>>("/users/me", payload).then(unwrap),
  changePassword: (payload: { currentPassword: string; newPassword: string }) =>
    apiClient
      .post<ApiEnvelope<{ message: string }>>("/users/me/password", payload)
      .then(unwrap),
  deleteAccount: (password: string) =>
    apiClient
      .delete<
        ApiEnvelope<{ message: string }>
      >("/users/me", { data: { password } })
      .then(unwrap),
};
export const adminUserService = {
  list: (
    params: {
      query?: string;
      status?: string;
      page?: number;
      size?: number;
    } = {},
  ) =>
    apiClient
      .get<ApiEnvelope<UserPage>>("/admin/users", { params })
      .then(unwrap),
  get: (id: string) =>
    apiClient.get<ApiEnvelope<AuthUser>>(`/admin/users/${id}`).then(unwrap),
  lock: (id: string) =>
    apiClient
      .patch<ApiEnvelope<AuthUser>>(`/admin/users/${id}/lock`)
      .then(unwrap),
  unlock: (id: string) =>
    apiClient
      .patch<ApiEnvelope<AuthUser>>(`/admin/users/${id}/unlock`)
      .then(unwrap),
  delete: (id: string) =>
    apiClient
      .delete<ApiEnvelope<{ message: string }>>(`/admin/users/${id}`)
      .then(unwrap),
};
export interface FoodApi {
  id: string;
  name: string;
  caloriesPer100g: number;
  proteinPer100g: number;
  carbohydratesPer100g: number;
  fatPer100g: number;
  fiberPer100g: number;
  sugarPer100g: number;
  sodiumMgPer100g: number;
  active: boolean;
  allergens: string[];
  sourceProvider: "INTERNAL" | "USDA" | "OPEN_FOOD_FACTS";
  externalId: string | null;
  sourceUrl: string | null;
  sourceUpdatedAt: string | null;
  lastImportedAt: string | null;
  createdAt: string;
  updatedAt: string;
}
export interface FoodPage {
  content: FoodApi[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export type MealType = "BREAKFAST" | "LUNCH" | "DINNER";
export interface FoodDiaryItemApi {
  id: string;
  foodId: string;
  foodName: string;
  logDate: string;
  mealType: MealType;
  quantityGrams: number;
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
  fiberGrams: number;
  sugarGrams: number;
  sodiumMg: number;
}
export interface NutritionSummary {
  date: string;
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
  targetCalories: number | null;
  targetProteinGrams: number | null;
  targetCarbohydratesGrams: number | null;
  targetFatGrams: number | null;
  meals: {
    mealType: MealType;
    items: FoodDiaryItemApi[];
    calories: number;
    proteinGrams: number;
    carbohydratesGrams: number;
    fatGrams: number;
  }[];
}
export interface FoodRequest {
  name: string;
  caloriesPer100g: number;
  proteinPer100g: number;
  carbohydratesPer100g: number;
  fatPer100g: number;
  fiberPer100g: number;
  sugarPer100g: number;
  sodiumMgPer100g: number;
  active: boolean;
  allergens?: string[];
}
export interface ExternalFoodSearchItem {
  provider: "USDA" | "OPEN_FOOD_FACTS";
  externalId: string;
  name: string | null;
  caloriesPer100g: number | null;
  proteinPer100g: number | null;
  carbohydratesPer100g: number | null;
  fatPer100g: number | null;
  fiberPer100g: number | null;
  sugarPer100g: number | null;
  sodiumMgPer100g: number | null;
  sourceUrl: string | null;
  sourceUpdatedAt: string | null;
  alreadyImported: boolean;
  importedFoodId: string | null;
  duplicateReason: string | null;
}
export interface ExternalFoodSearchResponse {
  provider: "USDA" | "OPEN_FOOD_FACTS";
  fallbackUsed: boolean;
  totalElements: number;
  items: ExternalFoodSearchItem[];
}
export interface ExternalFoodReference {
  provider: "USDA" | "OPEN_FOOD_FACTS";
  externalId: string;
}
export interface FoodImportItemResponse {
  provider: string;
  externalId: string;
  name: string | null;
  status: "IMPORTED" | "ALREADY_IMPORTED" | "FAILED";
  message: string;
  foodId: string | null;
}
export interface FoodImportResponse {
  results: FoodImportItemResponse[];
  importedCount: number;
  alreadyImportedCount: number;
  failedCount: number;
}
export const nutritionService = {
  diary: (date?: string) =>
    apiClient
      .get<
        ApiEnvelope<FoodDiaryItemApi[]>
      >("/nutrition/diary", { params: date ? { date } : undefined })
      .then(unwrap),
  summary: (date?: string) =>
    apiClient
      .get<
        ApiEnvelope<NutritionSummary>
      >("/nutrition/summary", { params: date ? { date } : undefined })
      .then(unwrap),
  addDiaryItem: (payload: {
    foodId: string;
    logDate: string;
    mealType: MealType;
    quantityGrams: number;
  }) =>
    apiClient
      .post<ApiEnvelope<FoodDiaryItemApi>>("/nutrition/diary/items", payload)
      .then(unwrap),
  updateDiaryItem: (
    id: string,
    payload: {
      foodId: string;
      logDate: string;
      mealType: MealType;
      quantityGrams: number;
    },
  ) =>
    apiClient
      .put<
        ApiEnvelope<FoodDiaryItemApi>
      >(`/nutrition/diary/items/${id}`, payload)
      .then(unwrap),
  deleteDiaryItem: (id: string) =>
    apiClient
      .delete<ApiEnvelope<{ message: string }>>(`/nutrition/diary/items/${id}`)
      .then(unwrap),
  targets: () =>
    apiClient
      .get<ApiEnvelope<NutritionTarget>>("/users/me/nutrition-targets")
      .then(unwrap),
};
export const foodService = {
  search: (
    params: {
      query?: string;
      minProtein?: number;
      maxCalories?: number;
      page?: number;
      size?: number;
    } = {},
  ) =>
    apiClient
      .get<ApiEnvelope<FoodPage>>("/foods/search", { params })
      .then(unwrap),
  detail: (id: string) =>
    apiClient.get<ApiEnvelope<FoodApi>>(`/foods/${id}`).then(unwrap),
};
export const savedFoodService = {
  list: () =>
    apiClient.get<ApiEnvelope<FoodApi[]>>("/users/me/saved-foods").then(unwrap),
  save: (foodId: string) =>
    apiClient
      .post<ApiEnvelope<FoodApi>>(`/users/me/saved-foods/${foodId}`)
      .then(unwrap),
  remove: (foodId: string) =>
    apiClient
      .delete<
        ApiEnvelope<{ message: string }>
      >(`/users/me/saved-foods/${foodId}`)
      .then(unwrap),
};
export interface MealPlanItemApi {
  id: string;
  foodId: string;
  foodName: string;
  displayOrder: number;
  quantityGrams: number;
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
}
export interface MealPlanMealApi {
  mealType: MealType;
  targetCalories: number;
  targetProteinGrams: number;
  targetCarbohydratesGrams: number;
  targetFatGrams: number;
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
  withinTolerance: boolean;
  warning: string | null;
  items: MealPlanItemApi[];
}
export interface MealPlanDayApi {
  dayIndex: number;
  date: string;
  dayOfWeek: WorkoutDayName;
  meals: MealPlanMealApi[];
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
}
export interface MealPlanApi {
  id: string;
  name: string;
  status: "DRAFT" | "ACTIVE" | "ARCHIVED";
  startDate: string;
  targetCalories: number;
  targetProteinGrams: number;
  targetCarbohydratesGrams: number;
  targetFatGrams: number;
  breakfastPercent: number;
  lunchPercent: number;
  dinnerPercent: number;
  assistantNote: string | null;
  days: MealPlanDayApi[];
  withinTolerance: boolean;
  warning: string | null;
  createdAt: string;
  updatedAt: string;
}
export interface MealPlanItemRequest {
  foodId: string;
  quantityGrams: number;
  displayOrder?: number;
}
export interface MealPlanUpdateRequest {
  name: string;
  startDate: string;
  status: MealPlanApi["status"];
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
  breakfastPercent: number;
  lunchPercent: number;
  dinnerPercent: number;
  days: { dayIndex: number; dayOfWeek: WorkoutDayName; meals: { mealType: MealType; items: MealPlanItemRequest[] }[] }[];
}
export interface MealPlanGenerateRequest {
  startDate?: string;
  name?: string;
  calories?: number;
  proteinGrams?: number;
  carbohydratesGrams?: number;
  fatGrams?: number;
  breakfastPercent?: number;
  lunchPercent?: number;
  dinnerPercent?: number;
}
export const mealPlanService = {
  list: () => apiClient.get<ApiEnvelope<MealPlanApi[]>>("/meal-plans").then(unwrap),
  current: (date?: string) => apiClient.get<ApiEnvelope<MealPlanApi>>("/meal-plans/current", { params: date ? { date } : undefined }).then(unwrap),
  get: (id: string) => apiClient.get<ApiEnvelope<MealPlanApi>>(`/meal-plans/${id}`).then(unwrap),
  generate: (payload: MealPlanGenerateRequest) =>
    apiClient.post<ApiEnvelope<MealPlanApi>>("/meal-plans/generate", payload).then(unwrap),
  update: (id: string, payload: MealPlanUpdateRequest) => apiClient.put<ApiEnvelope<MealPlanApi>>(`/meal-plans/${id}`, payload).then(unwrap),
  activate: (id: string) => apiClient.patch<ApiEnvelope<MealPlanApi>>(`/meal-plans/${id}/activate`).then(unwrap),
  regenerate: (id: string, payload: { dayIndex: number; mealType: MealType }) => apiClient.post<ApiEnvelope<MealPlanApi>>(`/meal-plans/${id}/regenerate`, payload).then(unwrap),
  moveItem: (id: string, payload: { itemId: string; sourceDayIndex: number; sourceMealType: MealType; targetDayIndex: number; targetMealType: MealType }) => apiClient.post<ApiEnvelope<MealPlanApi>>(`/meal-plans/${id}/move-item`, payload).then(unwrap),
  addDayToDiary: (id: string, payload: { dayIndex: number; logDate?: string }) => apiClient.post<ApiEnvelope<FoodDiaryItemApi[]>>(`/meal-plans/${id}/diary`, payload).then(unwrap),
  assistantSuggestions: (id: string, payload: { dayIndex: number; mealType: MealType }) => apiClient.post<ApiEnvelope<string>>(`/meal-plans/${id}/assistant-suggestions`, payload).then(unwrap),
  archive: (id: string) => apiClient.delete<ApiEnvelope<null>>(`/meal-plans/${id}`).then(unwrap),
};
export const adminFoodService = {
  list: (params: { query?: string; page?: number; size?: number } = {}) =>
    apiClient
      .get<ApiEnvelope<FoodPage>>("/admin/foods", { params })
      .then(unwrap),
  create: (payload: FoodRequest) =>
    apiClient.post<ApiEnvelope<FoodApi>>("/admin/foods", payload).then(unwrap),
  update: (id: string, payload: FoodRequest) =>
    apiClient
      .put<ApiEnvelope<FoodApi>>(`/admin/foods/${id}`, payload)
      .then(unwrap),
  delete: (id: string) =>
    apiClient
      .delete<ApiEnvelope<{ message: string }>>(`/admin/foods/${id}`)
      .then(unwrap),
  externalSearch: (params: { query?: string; barcode?: string; provider?: "USDA" | "OPEN_FOOD_FACTS"; page?: number; size?: number } = {}) =>
    apiClient.get<ApiEnvelope<ExternalFoodSearchResponse>>("/admin/foods/external/search", { params }).then(unwrap),
  importExternal: (items: ExternalFoodReference[]) =>
    apiClient.post<ApiEnvelope<FoodImportResponse>>("/admin/foods/import", { items }).then(unwrap),
  sync: (id: string) =>
    apiClient.post<ApiEnvelope<FoodApi>>(`/admin/foods/${id}/sync`).then(unwrap),
};
export const recipeService = {
  list: () => apiClient.get("/recipes"),
  create: (payload: unknown) => apiClient.post("/recipes", payload),
};
export type WorkoutDayName =
  | "MONDAY"
  | "TUESDAY"
  | "WEDNESDAY"
  | "THURSDAY"
  | "FRIDAY"
  | "SATURDAY"
  | "SUNDAY";
export type WorkoutPlanStatus = "DRAFT" | "ACTIVE" | "INACTIVE";
export type WorkoutTrackingType = "REPS" | "TIME";
export interface ExerciseApi {
  id: string;
  name: string;
  muscleGroup: string;
  equipment: string;
  difficulty: string;
  trackingType: WorkoutTrackingType;
  instructions: string[];
  active: boolean;
}
export interface ExercisePage {
  content: ExerciseApi[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface WorkoutPlanExerciseApi {
  id: string;
  exerciseId: string;
  exerciseName: string;
  trackingType: WorkoutTrackingType;
  sets: number;
  reps: number | null;
  seconds: number | null;
  displayOrder: number;
  exerciseAvailable: boolean;
}
export interface WorkoutDayApi {
  dayOfWeek: WorkoutDayName;
  restDay: boolean;
  title: string | null;
  exercises: WorkoutPlanExerciseApi[];
}
export interface WorkoutPlanApi {
  id: string;
  userId: string;
  name: string;
  goal: string;
  description: string | null;
  status: WorkoutPlanStatus;
  days: WorkoutDayApi[];
  createdAt: string;
  updatedAt: string;
}
export interface WorkoutPlanExerciseRequest {
  exerciseId: string;
  sets: number;
  reps?: number;
  seconds?: number;
}
export interface WorkoutDayRequest {
  dayOfWeek: WorkoutDayName;
  restDay: boolean;
  title?: string;
  exercises: WorkoutPlanExerciseRequest[];
}
export interface WorkoutPlanRequest {
  name: string;
  goal: string;
  description?: string;
  status: WorkoutPlanStatus;
  days: WorkoutDayRequest[];
}
export interface WorkoutCalendarDayApi {
  date: string;
  dayOfWeek: WorkoutDayName;
  restDay: boolean;
  planned: boolean;
  title: string | null;
  planId: string | null;
  completed: boolean;
}
export interface WorkoutCompletionApi {
  id: string;
  planId: string;
  planName: string;
  scheduledDate: string;
  completedAt: string;
}
export const workoutService = {
  exercises: (params: { query?: string; muscleGroup?: string; equipment?: string; difficulty?: string; page?: number; size?: number } = {}) =>
    apiClient.get<ApiEnvelope<ExercisePage>>("/exercises", { params }).then(unwrap),
  exercise: (id: string) => apiClient.get<ApiEnvelope<ExerciseApi>>(`/exercises/${id}`).then(unwrap),
  plans: () => apiClient.get<ApiEnvelope<WorkoutPlanApi[]>>("/workouts/plans").then(unwrap),
  plan: (id: string) => apiClient.get<ApiEnvelope<WorkoutPlanApi>>(`/workouts/plans/${id}`).then(unwrap),
  createPlan: (payload: WorkoutPlanRequest) => apiClient.post<ApiEnvelope<WorkoutPlanApi>>("/workouts/plans", payload).then(unwrap),
  updatePlan: (id: string, payload: WorkoutPlanRequest) => apiClient.put<ApiEnvelope<WorkoutPlanApi>>(`/workouts/plans/${id}`, payload).then(unwrap),
  activatePlan: (id: string) => apiClient.patch<ApiEnvelope<WorkoutPlanApi>>(`/workouts/plans/${id}/activate`).then(unwrap),
  deactivatePlan: (id: string) => apiClient.delete<ApiEnvelope<null>>(`/workouts/plans/${id}`).then(unwrap),
  calendar: (params: { from?: string; to?: string } = {}) => apiClient.get<ApiEnvelope<WorkoutCalendarDayApi[]>>("/workouts/calendar", { params }).then(unwrap),
  completeDay: (scheduledDate: string) => apiClient.post<ApiEnvelope<WorkoutCompletionApi>>("/workouts/completions", { scheduledDate }).then(unwrap),
  uncompleteDay: (date: string) => apiClient.delete<ApiEnvelope<null>>(`/workouts/completions/${date}`).then(unwrap),
  history: () => apiClient.get<ApiEnvelope<WorkoutCompletionApi[]>>("/workouts/history").then(unwrap),
};
export const adminWorkoutService = {
  exercises: (params: { query?: string; page?: number; size?: number } = {}) => apiClient.get<ApiEnvelope<ExercisePage>>("/admin/exercises", { params }).then(unwrap),
  createExercise: (payload: { name: string; muscleGroup: string; equipment: string; difficulty: string; trackingType: WorkoutTrackingType; instructions: string[]; active: boolean }) => apiClient.post<ApiEnvelope<ExerciseApi>>("/admin/exercises", payload).then(unwrap),
  importExercises: (payload: { name: string; muscleGroup: string; equipment: string; difficulty: string; trackingType: WorkoutTrackingType; instructions: string[]; active: boolean }[]) => apiClient.post<ApiEnvelope<ExerciseApi[]>>("/admin/exercises/import", payload).then(unwrap),
  updateExercise: (id: string, payload: { name: string; muscleGroup: string; equipment: string; difficulty: string; trackingType: WorkoutTrackingType; instructions: string[]; active: boolean }) => apiClient.put<ApiEnvelope<ExerciseApi>>(`/admin/exercises/${id}`, payload).then(unwrap),
  deleteExercise: (id: string) => apiClient.delete<ApiEnvelope<{ message: string }>>(`/admin/exercises/${id}`).then(unwrap),
  plans: () => apiClient.get<ApiEnvelope<WorkoutPlanApi[]>>("/admin/workouts/plans").then(unwrap),
  history: () => apiClient.get<ApiEnvelope<WorkoutCompletionApi[]>>("/admin/workouts/history").then(unwrap),
};
export const progressService = {
  measurements: () => apiClient.get("/progress"),
  create: (payload: unknown) => apiClient.post("/progress", payload),
};
export const aiService = {
  send: (message: string) => apiClient.post("/ai/messages", { message }),
};
export const notificationService = {
  list: () => apiClient.get("/notifications"),
  markRead: (id: string) =>
    apiClient.patch(`/notifications/${id}`, { read: true }),
};

export type HealthGender = "MALE" | "FEMALE";
export type ActivityLevel =
  | "SEDENTARY"
  | "LIGHTLY_ACTIVE"
  | "MODERATELY_ACTIVE"
  | "VERY_ACTIVE"
  | "EXTRA_ACTIVE";
export type HealthGoal = "LOSE_WEIGHT" | "MAINTAIN_WEIGHT" | "GAIN_WEIGHT";
export interface NutritionTarget {
  calories: number;
  proteinGrams: number;
  carbohydratesGrams: number;
  fatGrams: number;
  bmr: number;
  tdee: number;
  calculatedAt: string;
}
export interface HealthProfile {
  id: string;
  gender: HealthGender;
  dateOfBirth: string;
  heightCm: number;
  currentWeightKg: number;
  activityLevel: ActivityLevel;
  goal: HealthGoal;
  targetWeightKg: number | null;
  allergies: string[];
  onboardingCompleted: boolean;
  bmi: number;
  nutritionTarget: NutritionTarget | null;
}
export interface OnboardingPayload {
  gender: HealthGender;
  dateOfBirth: string;
  heightCm: number;
  currentWeightKg: number;
  activityLevel: ActivityLevel;
  goal: HealthGoal;
  targetWeightKg: number | null;
  allergies?: string[];
}
export interface WeightMeasurementApi {
  id: string;
  measuredAt: string;
  weightKg: number;
}
export const healthService = {
  completeOnboarding: (payload: OnboardingPayload) =>
    apiClient
      .put<ApiEnvelope<HealthProfile>>("/users/me/onboarding", payload)
      .then(unwrap),
  profile: () =>
    apiClient
      .get<ApiEnvelope<HealthProfile>>("/users/me/health-profile")
      .then(unwrap),
  targets: () =>
    apiClient
      .get<ApiEnvelope<NutritionTarget>>("/users/me/nutrition-targets")
      .then(unwrap),
  recalculate: () =>
    apiClient
      .post<
        ApiEnvelope<NutritionTarget>
      >("/users/me/nutrition-targets/recalculate")
      .then(unwrap),
  weightHistory: (params: { from?: string; to?: string } = {}) =>
    apiClient
      .get<
        ApiEnvelope<WeightMeasurementApi[]>
      >("/users/me/weight-history", { params })
      .then(unwrap),
  createMeasurement: (payload: { weightKg: number; measuredAt: string }) =>
    apiClient
      .post<
        ApiEnvelope<WeightMeasurementApi>
      >("/users/me/measurements", payload)
      .then(unwrap),
  updateMeasurement: (
    id: string,
    payload: { weightKg: number; measuredAt: string },
  ) =>
    apiClient
      .put<
        ApiEnvelope<WeightMeasurementApi>
      >(`/users/me/measurements/${id}`, payload)
      .then(unwrap),
  deleteMeasurement: (id: string) =>
    apiClient
      .delete<ApiEnvelope<{ message: string }>>(`/users/me/measurements/${id}`)
      .then(unwrap),
};
export interface DashboardDailyNutrition {
  date: string;
  calories: number;
  targetCalories: number | null;
}
export interface DashboardSummary {
  date: string;
  nutrition: NutritionSummary;
  calorieHistory: DashboardDailyNutrition[];
  weightHistory: WeightMeasurementApi[];
  currentWeightKg: number;
  startingWeightKg: number;
  targetWeightKg: number | null;
  weightChangeKg: number;
  goal: HealthGoal;
}
export const dashboardService = {
  summary: (date?: string) =>
    apiClient
      .get<
        ApiEnvelope<DashboardSummary>
      >("/dashboard/summary", { params: date ? { date } : undefined })
      .then(unwrap),
};
