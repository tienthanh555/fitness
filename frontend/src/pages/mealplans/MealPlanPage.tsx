import { useEffect, useMemo, useState } from "react";
import axios from "axios";
import { CalendarDays, Check, RefreshCw, Save, Sparkles, WandSparkles } from "lucide-react";
import { Badge, Button, Card, Input, Label, Select, Skeleton } from "@/components/ui";
import { PageHeader } from "@/components/common";
import {
  foodService,
  healthService,
  mealPlanService,
  type FoodApi,
  type HealthProfile,
  type MealPlanApi,
  type MealPlanDayApi,
  type MealPlanItemApi,
  type MealPlanMealApi,
  type MealPlanUpdateRequest,
  type MealType,
  type WorkoutDayName,
} from "@/services";

const mealTypes: MealType[] = ["BREAKFAST", "LUNCH", "DINNER"];
const labels: Record<WorkoutDayName, string> = {
  MONDAY: "Monday", TUESDAY: "Tuesday", WEDNESDAY: "Wednesday", THURSDAY: "Thursday",
  FRIDAY: "Friday", SATURDAY: "Saturday", SUNDAY: "Sunday",
};
const dateNow = () => new Date().toISOString().slice(0, 10);
const errorMessage = (error: unknown) => axios.isAxiosError(error)
  ? ((error.response?.data as { message?: string } | undefined)?.message ?? "Meal plan request failed")
  : "Meal plan request failed";

export function MealPlanPage() {
  const [profile, setProfile] = useState<HealthProfile | null>(null);
  const [plan, setPlan] = useState<MealPlanApi | null>(null);
  const [foods, setFoods] = useState<FoodApi[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedDay, setSelectedDay] = useState(0);
  const [startDate, setStartDate] = useState(dateNow());
  const [percentages, setPercentages] = useState({ breakfast: 30, lunch: 40, dinner: 30 });
  const [assistantText, setAssistantText] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([healthService.profile(), mealPlanService.list(), foodService.search({ size: 100 })])
      .then(([nextProfile, plans, foodPage]) => {
        setProfile(nextProfile);
        const current = plans.find((item) => item.status === "ACTIVE") ?? plans.find((item) => item.status === "DRAFT") ?? null;
        setPlan(current);
        if (current) {
          setStartDate(current.startDate);
          setPercentages({ breakfast: current.breakfastPercent, lunch: current.lunchPercent, dinner: current.dinnerPercent });
        }
        setFoods(foodPage.content);
      })
      .catch((requestError) => setError(errorMessage(requestError)))
      .finally(() => setLoading(false));
  }, []);

  const generate = async () => {
    setBusy(true); setError(null);
    try {
      const generated = await mealPlanService.generate({ startDate, breakfastPercent: percentages.breakfast, lunchPercent: percentages.lunch, dinnerPercent: percentages.dinner });
      setPlan(generated); setSelectedDay(0);
    } catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); }
  };

  const updateDay = (day: MealPlanDayApi) => setPlan((current) => {
    if (!current) return current;
    const days = current.days.map((item) => item.dayIndex === day.dayIndex ? day : item);
    const withinTolerance = days.every((value) => value.meals.every((meal) => meal.withinTolerance));
    return { ...current, days, withinTolerance, warning: withinTolerance ? null : "One or more meals are outside the recommended nutrition tolerance." };
  });
  const updateItem = (day: MealPlanDayApi, meal: MealPlanMealApi, item: MealPlanItemApi, patch: Partial<MealPlanItemApi>) => {
    const nextDay: MealPlanDayApi = { ...day, meals: day.meals.map((entry) => entry.mealType === meal.mealType ? { ...entry, items: entry.items.map((value) => value.id === item.id ? { ...value, ...patch } : value) } : entry) };
    updateDay(recalculateDay(nextDay));
  };

  const save = async () => {
    if (!plan) return;
    if (!plan.withinTolerance && !window.confirm("Some meals are outside the recommended nutrition tolerance. Save anyway?")) return;
    setBusy(true); setError(null);
    try {
      const updated = await mealPlanService.update(plan.id, toUpdateRequest(plan));
      setPlan(updated);
    } catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); }
  };

  const activate = async () => { if (!plan) return; setBusy(true); try { setPlan(await mealPlanService.activate(plan.id)); } catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); } };
  const regenerate = async (mealType: MealType) => { if (!plan) return; setBusy(true); try { setPlan(await mealPlanService.regenerate(plan.id, { dayIndex: selectedDay, mealType })); } catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); } };
  const moveItem = async (item: MealPlanItemApi, sourceMealType: MealType, targetMealType: MealType) => {
    if (!plan || sourceMealType === targetMealType) return;
    setBusy(true); setError(null);
    try { setPlan(await mealPlanService.moveItem(plan.id, { itemId: item.id, sourceDayIndex: selectedDay, sourceMealType, targetDayIndex: selectedDay, targetMealType })); }
    catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); }
  };
  const addDayToDiary = async () => {
    if (!plan) return;
    setBusy(true); setError(null);
    try { await mealPlanService.addDayToDiary(plan.id, { dayIndex: selectedDay, logDate: dateNow() }); setError("Selected day was added to today's diary."); }
    catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); }
  };
  const suggest = async (mealType: MealType) => {
    if (!plan) return;
    setBusy(true); setError(null);
    try { setAssistantText(await mealPlanService.assistantSuggestions(plan.id, { dayIndex: selectedDay, mealType })); }
    catch (requestError) { setError(errorMessage(requestError)); } finally { setBusy(false); }
  };

  if (loading) return <div className="space-y-4"><Skeleton className="h-24" /><Skeleton className="h-96" /></div>;
  const day = plan?.days.find((item) => item.dayIndex === selectedDay) ?? plan?.days[0];
  return <div>
    <PageHeader title="Automatic meal plan" description="A seven-day plan calculated from your nutrition target and allergy profile." action={<Button onClick={() => void generate()} loading={busy}><WandSparkles className="h-4 w-4" />Generate week</Button>} />
    {error && <div className="mb-5 rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-700">{error}</div>}
    <Card className="mb-5 p-5"><div className="grid gap-4 md:grid-cols-[1fr_1fr_1fr_1fr]"><div><Label>Week starts</Label><Input type="date" value={startDate} onChange={(event) => setStartDate(event.target.value)} /></div><PercentInput label="Breakfast %" value={percentages.breakfast} onChange={(value) => setPercentages((current) => ({ ...current, breakfast: value }))} /><PercentInput label="Lunch %" value={percentages.lunch} onChange={(value) => setPercentages((current) => ({ ...current, lunch: value }))} /><PercentInput label="Dinner %" value={percentages.dinner} onChange={(value) => setPercentages((current) => ({ ...current, dinner: value }))} /></div><p className="mt-3 text-xs text-slate-400">Default split is 30 / 40 / 30. Foods matching your allergies are excluded automatically{profile?.allergies.length ? ` (${profile.allergies.join(", ")})` : ""}.</p></Card>
    {!plan ? <Card className="p-10 text-center"><CalendarDays className="mx-auto h-10 w-10 text-brand-500" /><h2 className="mt-3 text-lg font-bold">No meal plan yet</h2><p className="mt-1 text-sm text-slate-500">Generate a draft week and adjust any quantity before activating it.</p><Button className="mt-5" onClick={() => void generate()} loading={busy}>Generate my week</Button></Card> : <>
      <div className="mb-5 flex items-center gap-2 overflow-x-auto pb-1">{plan.days.map((item) => <button key={item.dayIndex} onClick={() => setSelectedDay(item.dayIndex)} className={`min-w-[116px] rounded-xl border px-3 py-3 text-left ${selectedDay === item.dayIndex ? "border-brand-500 bg-brand-50 text-brand-700" : "bg-white text-slate-500"}`}><p className="text-xs font-bold">{labels[item.dayOfWeek]}</p><p className="mt-1 text-[11px]">{item.date}</p></button>)}</div>
      <div className="mb-5 flex flex-wrap items-center gap-3"><Badge tone={plan.status === "ACTIVE" ? "green" : "blue"}>{plan.status}</Badge><span className="text-sm text-slate-500">Target {plan.targetCalories} kcal · {plan.targetProteinGrams}g protein · {plan.targetCarbohydratesGrams}g carbs · {plan.targetFatGrams}g fat</span>{plan.assistantNote && <span className="flex items-center gap-1 text-xs text-slate-400"><Sparkles className="h-3 w-3" />Gemini note available</span>}<div className="ml-auto flex flex-wrap gap-2"><Button variant="secondary" onClick={() => void addDayToDiary()} loading={busy}>Add day to diary</Button><Button variant="secondary" onClick={() => void save()} loading={busy}><Save className="h-4 w-4" />Save changes</Button>{plan.status !== "ACTIVE" && <Button onClick={() => void activate()} loading={busy}><Check className="h-4 w-4" />Activate week</Button>}</div></div>
      {assistantText && <Card className="mb-5 border-brand-200 bg-brand-50 p-4 text-sm text-brand-900"><div className="flex items-center gap-2 font-bold"><Sparkles className="h-4 w-4" />Gemini suggestions</div><p className="mt-2 whitespace-pre-line">{assistantText}</p></Card>}
      {day && <div className="grid gap-4 lg:grid-cols-3">{mealTypes.map((mealType) => { const meal = day.meals.find((item) => item.mealType === mealType); return meal ? <MealCard key={mealType} meal={meal} foods={foods} busy={busy} onQuantity={(item, quantity) => updateItem(day, meal, item, { quantityGrams: quantity, calories: per100(item, foods, "caloriesPer100g") * quantity / 100, proteinGrams: per100(item, foods, "proteinPer100g") * quantity / 100, carbohydratesGrams: per100(item, foods, "carbohydratesPer100g") * quantity / 100, fatGrams: per100(item, foods, "fatPer100g") * quantity / 100 })} onFood={(item, food) => updateItem(day, meal, item, { foodId: food.id, foodName: food.name, calories: food.caloriesPer100g * item.quantityGrams / 100, proteinGrams: food.proteinPer100g * item.quantityGrams / 100, carbohydratesGrams: food.carbohydratesPer100g * item.quantityGrams / 100, fatGrams: food.fatPer100g * item.quantityGrams / 100 })} onMove={(item, targetMeal) => void moveItem(item, mealType, targetMeal)} onRegenerate={() => void regenerate(mealType)} onSuggest={() => void suggest(mealType)} /> : null; })}</div>}
      {plan.warning && <div className="mt-5 rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-800">{plan.warning} Saving will ask for confirmation.</div>}
    </>}
  </div>;
}

function PercentInput({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) { return <div><Label>{label}</Label><Input type="number" min={1} max={98} value={value} onChange={(event) => onChange(Number(event.target.value))} /></div>; }
function per100(item: MealPlanItemApi, foods: FoodApi[], key: "caloriesPer100g" | "proteinPer100g" | "carbohydratesPer100g" | "fatPer100g") { return foods.find((food) => food.id === item.foodId)?.[key] ?? item[key === "caloriesPer100g" ? "calories" : key === "proteinPer100g" ? "proteinGrams" : key === "carbohydratesPer100g" ? "carbohydratesGrams" : "fatGrams"] * 100 / item.quantityGrams; }
function recalculateDay(day: MealPlanDayApi): MealPlanDayApi {
  const meals = day.meals.map((meal) => {
    const calories = meal.items.reduce((sum, item) => sum + item.calories, 0);
    const protein = meal.items.reduce((sum, item) => sum + item.proteinGrams, 0);
    const withinTolerance = calories >= meal.targetCalories * .95 && calories <= meal.targetCalories * 1.05 && protein >= meal.targetProteinGrams * .95;
    return { ...meal, calories, proteinGrams: protein, carbohydratesGrams: meal.items.reduce((sum, item) => sum + item.carbohydratesGrams, 0), fatGrams: meal.items.reduce((sum, item) => sum + item.fatGrams, 0), withinTolerance, warning: withinTolerance ? null : "Nutrition is outside the recommended tolerance; review quantities before saving." };
  });
  return { ...day, meals, calories: meals.reduce((sum, meal) => sum + meal.calories, 0), proteinGrams: meals.reduce((sum, meal) => sum + meal.proteinGrams, 0), carbohydratesGrams: meals.reduce((sum, meal) => sum + meal.carbohydratesGrams, 0), fatGrams: meals.reduce((sum, meal) => sum + meal.fatGrams, 0) };
}
function toUpdateRequest(plan: MealPlanApi): MealPlanUpdateRequest { return { name: plan.name, startDate: plan.startDate, status: plan.status, calories: plan.targetCalories, proteinGrams: plan.targetProteinGrams, carbohydratesGrams: plan.targetCarbohydratesGrams, fatGrams: plan.targetFatGrams, breakfastPercent: plan.breakfastPercent, lunchPercent: plan.lunchPercent, dinnerPercent: plan.dinnerPercent, days: plan.days.map((day) => ({ dayIndex: day.dayIndex, dayOfWeek: day.dayOfWeek, meals: day.meals.map((meal) => ({ mealType: meal.mealType, items: meal.items.map((item) => ({ foodId: item.foodId, quantityGrams: item.quantityGrams, displayOrder: item.displayOrder })) })) })) }; }

function MealCard({ meal, foods, busy, onQuantity, onFood, onMove, onRegenerate, onSuggest }: { meal: MealPlanMealApi; foods: FoodApi[]; busy: boolean; onQuantity: (item: MealPlanItemApi, quantity: number) => void; onFood: (item: MealPlanItemApi, food: FoodApi) => void; onMove: (item: MealPlanItemApi, targetMeal: MealType) => void; onRegenerate: () => void; onSuggest: () => void }) {
  return <Card className="p-5"><div className="flex items-start justify-between"><div><h2 className="font-bold">{meal.mealType.charAt(0) + meal.mealType.slice(1).toLowerCase()}</h2><p className="mt-1 text-xs text-slate-400">Target {meal.targetCalories} kcal</p></div><div className="flex gap-1"><Button size="sm" variant="ghost" onClick={onSuggest} loading={busy}><Sparkles className="h-4 w-4" /></Button><Button size="sm" variant="ghost" onClick={onRegenerate} loading={busy}><RefreshCw className="h-4 w-4" /></Button></div></div><div className="mt-4 space-y-3">{meal.items.map((item) => <div key={item.id} className="rounded-xl border p-3"><Select value={item.foodId} onChange={(event) => { const food = foods.find((value) => value.id === event.target.value); if (food) onFood(item, food); }}><option value={item.foodId}>{item.foodName}</option>{foods.filter((food) => food.id !== item.foodId).sort((a, b) => macroDistance(a, item) - macroDistance(b, item)).map((food) => <option key={food.id} value={food.id}>{food.name}</option>)}</Select><div className="mt-2 flex items-center gap-2"><Input type="number" min={1} step="5" value={item.quantityGrams} onChange={(event) => onQuantity(item, Math.max(1, Number(event.target.value)))} /><span className="text-xs text-slate-400">grams</span><span className="ml-auto text-xs font-semibold text-slate-500">{Math.round(item.calories)} kcal</span></div><Select className="mt-2" defaultValue="" onChange={(event) => { if (event.target.value) onMove(item, event.target.value as MealType); }}><option value="">Move to another meal...</option>{mealTypes.filter((type) => type !== meal.mealType).map((type) => <option key={type} value={type}>{type.charAt(0) + type.slice(1).toLowerCase()}</option>)}</Select></div>)}</div><div className="mt-4 grid grid-cols-4 gap-2 border-t pt-3 text-center text-xs"><div><span className="text-slate-400">Calories</span><strong className="mt-1 block">{Math.round(meal.calories)}</strong></div><div><span className="text-slate-400">Protein</span><strong className="mt-1 block">{Math.round(meal.proteinGrams)}g</strong></div><div><span className="text-slate-400">Carbs</span><strong className="mt-1 block">{Math.round(meal.carbohydratesGrams)}g</strong></div><div><span className="text-slate-400">Fat</span><strong className="mt-1 block">{Math.round(meal.fatGrams)}g</strong></div></div>{meal.warning && <p className="mt-3 text-xs text-amber-700">{meal.warning}</p>}</Card>;
}

function macroDistance(food: FoodApi, item: MealPlanItemApi) {
  const grams = item.quantityGrams / 100;
  return Math.abs(food.caloriesPer100g * grams - item.calories) / Math.max(1, item.calories)
    + Math.abs(food.proteinPer100g * grams - item.proteinGrams) / Math.max(1, item.proteinGrams)
    + Math.abs(food.carbohydratesPer100g * grams - item.carbohydratesGrams) / Math.max(1, item.carbohydratesGrams)
    + Math.abs(food.fatPer100g * grams - item.fatGrams) / Math.max(1, item.fatGrams);
}
