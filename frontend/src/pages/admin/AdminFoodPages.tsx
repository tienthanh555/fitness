import { useCallback, useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Apple, CloudDownload, Edit3, Plus, SearchX, Trash2 } from "lucide-react";
import { EmptyState, PageHeader, SearchInput } from "@/components/common";
import { Badge, Button, Card, Input, Label, Modal, Select, Skeleton } from "@/components/ui";
import { adminFoodService, type ExternalFoodSearchItem, type FoodApi, type FoodImportItemResponse, type FoodPage, type FoodRequest } from "@/services";

type FoodFormState = {
  name: string;
  caloriesPer100g: string;
  proteinPer100g: string;
  carbohydratesPer100g: string;
  fatPer100g: string;
  fiberPer100g: string;
  sugarPer100g: string;
  sodiumMgPer100g: string;
  active: boolean;
  allergens: string;
};
type NumericField = Exclude<keyof FoodFormState, "name" | "active" | "allergens">;

const emptyForm: FoodFormState = {
  name: "",
  caloriesPer100g: "",
  proteinPer100g: "",
  carbohydratesPer100g: "",
  fatPer100g: "",
  fiberPer100g: "",
  sugarPer100g: "",
  sodiumMgPer100g: "",
  active: true,
  allergens: "",
};

const numericFields: { key: NumericField; label: string; unit: string }[] = [
  { key: "caloriesPer100g", label: "Calories", unit: "kcal / 100g" },
  { key: "proteinPer100g", label: "Protein", unit: "g / 100g" },
  { key: "carbohydratesPer100g", label: "Carbohydrates", unit: "g / 100g" },
  { key: "fatPer100g", label: "Fat", unit: "g / 100g" },
  { key: "fiberPer100g", label: "Fiber", unit: "g / 100g" },
  { key: "sugarPer100g", label: "Sugar", unit: "g / 100g" },
  { key: "sodiumMgPer100g", label: "Sodium", unit: "mg / 100g" },
];

function errorMessage(error: unknown) {
  if (axios.isAxiosError(error)) {
    return (error.response?.data as { message?: string } | undefined)?.message ?? "The request could not be completed.";
  }
  return "The request could not be completed.";
}

function formFromFood(food: FoodApi): FoodFormState {
  return {
    name: food.name,
    caloriesPer100g: String(food.caloriesPer100g),
    proteinPer100g: String(food.proteinPer100g),
    carbohydratesPer100g: String(food.carbohydratesPer100g),
    fatPer100g: String(food.fatPer100g),
    fiberPer100g: String(food.fiberPer100g),
    sugarPer100g: String(food.sugarPer100g),
    sodiumMgPer100g: String(food.sodiumMgPer100g),
    active: food.active,
    allergens: food.allergens.join(", "),
  };
}

function requestFromForm(form: FoodFormState): FoodRequest {
  return {
    name: form.name.trim(),
    caloriesPer100g: Number(form.caloriesPer100g),
    proteinPer100g: Number(form.proteinPer100g),
    carbohydratesPer100g: Number(form.carbohydratesPer100g),
    fatPer100g: Number(form.fatPer100g),
    fiberPer100g: Number(form.fiberPer100g),
    sugarPer100g: Number(form.sugarPer100g),
    sodiumMgPer100g: Number(form.sodiumMgPer100g),
    active: form.active,
    allergens: form.allergens.split(",").map((value) => value.trim()).filter(Boolean),
  };
}

function externalKey(item: ExternalFoodSearchItem) {
  return `${item.provider}:${item.externalId}`;
}

export function AdminFoodPage() {
  const [query, setQuery] = useState("");
  const [submittedQuery, setSubmittedQuery] = useState("");
  const [result, setResult] = useState<FoodPage>({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 });
  const [selected, setSelected] = useState<FoodApi | null>(null);
  const [form, setForm] = useState<FoodFormState>(emptyForm);
  const [modalOpen, setModalOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [externalQuery, setExternalQuery] = useState("");
  const [externalBarcode, setExternalBarcode] = useState("");
  const [externalProvider, setExternalProvider] = useState<"" | "USDA" | "OPEN_FOOD_FACTS">("");
  const [externalItems, setExternalItems] = useState<ExternalFoodSearchItem[]>([]);
  const [externalProviderUsed, setExternalProviderUsed] = useState<string | null>(null);
  const [fallbackUsed, setFallbackUsed] = useState(false);
  const [externalLoading, setExternalLoading] = useState(false);
  const [externalError, setExternalError] = useState<string | null>(null);
  const [selectedExternal, setSelectedExternal] = useState<Set<string>>(new Set());
  const [importSummary, setImportSummary] = useState<string | null>(null);
  const [importDetails, setImportDetails] = useState<FoodImportItemResponse[]>([]);
  const [syncingId, setSyncingId] = useState<string | null>(null);

  const load = useCallback(async (page = 0) => {
    setLoading(true);
    setError(null);
    try {
      setResult(await adminFoodService.list({ query: submittedQuery || undefined, page, size: 20 }));
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, [submittedQuery]);

  useEffect(() => {
    const timer = window.setTimeout(() => void load(0), 0);
    return () => window.clearTimeout(timer);
  }, [load]);

  const openCreate = () => {
    setSelected(null);
    setForm({ ...emptyForm });
    setModalOpen(true);
  };
  const openEdit = (food: FoodApi) => {
    setSelected(food);
    setForm(formFromFood(food));
    setModalOpen(true);
  };
  const updateField = <K extends keyof FoodFormState>(key: K, value: FoodFormState[K]) => {
    setForm((current) => ({ ...current, [key]: value }));
  };
  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const payload = requestFromForm(form);
      if (selected) await adminFoodService.update(selected.id, payload);
      else await adminFoodService.create(payload);
      setModalOpen(false);
      await load(result.page);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };
  const deactivate = async (food: FoodApi) => {
    setError(null);
    try {
      await adminFoodService.delete(food.id);
      await load(result.page);
    } catch (requestError) {
      setError(errorMessage(requestError));
    }
  };

  const searchExternal = async (event: FormEvent) => {
    event.preventDefault();
    if (!externalQuery.trim() && !externalBarcode.trim()) {
      setExternalError("Enter a food name or barcode.");
      return;
    }
    setExternalLoading(true);
    setExternalError(null);
    setImportSummary(null);
    setImportDetails([]);
    try {
      const response = await adminFoodService.externalSearch({
        query: externalQuery.trim() || undefined,
        barcode: externalBarcode.trim() || undefined,
        provider: externalProvider || undefined,
        page: 0,
        size: 20,
      });
      setExternalItems(response.items);
      setExternalProviderUsed(response.provider);
      setFallbackUsed(response.fallbackUsed);
      setSelectedExternal(new Set());
    } catch (requestError) {
      setExternalError(errorMessage(requestError));
    } finally {
      setExternalLoading(false);
    }
  };

  const importExternal = async (items: ExternalFoodSearchItem[]) => {
    if (!items.length) return;
    setExternalLoading(true);
    setExternalError(null);
    try {
      const result = await adminFoodService.importExternal(items.map((item) => ({ provider: item.provider, externalId: item.externalId })));
      setImportSummary(`Imported ${result.importedCount}, already imported ${result.alreadyImportedCount}, failed ${result.failedCount}.`);
      setImportDetails(result.results.filter((entry) => entry.status !== "IMPORTED"));
      setExternalItems((current) => current.map((item) => {
        const outcome = result.results.find((entry) => entry.provider === item.provider && entry.externalId === item.externalId);
        return outcome?.status === "IMPORTED" ? { ...item, alreadyImported: true, duplicateReason: "Imported just now" } : item;
      }));
      setSelectedExternal(new Set());
      await load(0);
    } catch (requestError) {
      setExternalError(errorMessage(requestError));
    } finally {
      setExternalLoading(false);
    }
  };

  const syncFood = async (food: FoodApi) => {
    setSyncingId(food.id);
    setError(null);
    try {
      await adminFoodService.sync(food.id);
      await load(result.page);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setSyncingId(null);
    }
  };

  return (
    <div>
      <PageHeader
        title="Food Management"
        description="Maintain the internal food database used by food search and diary logging. All values are stored per 100g."
        action={<Button onClick={openCreate}><Plus className="h-4 w-4" />Add food</Button>}
      />
      <Card className="mb-5 p-5 md:p-6">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div><div className="flex items-center gap-2"><CloudDownload className="h-5 w-5 text-brand-600" /><h2 className="font-bold">Import from external provider</h2></div><p className="mt-1 text-sm text-slate-500">USDA is searched first. Open Food Facts is used automatically when USDA is unavailable or has no result.</p></div>
          {externalProviderUsed && <Badge tone="blue">Source: {externalProviderUsed === "OPEN_FOOD_FACTS" ? "Open Food Facts" : externalProviderUsed}{fallbackUsed ? " · fallback" : ""}</Badge>}
        </div>
        <form onSubmit={(event) => void searchExternal(event)} className="mt-4 grid gap-3 md:grid-cols-[1fr_190px_180px_auto]">
          <Input value={externalQuery} onChange={(event) => setExternalQuery(event.target.value)} placeholder="Search external food name..." />
          <Input value={externalBarcode} onChange={(event) => setExternalBarcode(event.target.value)} placeholder="Barcode (optional)" />
          <Select value={externalProvider} onChange={(event) => setExternalProvider(event.target.value as "" | "USDA" | "OPEN_FOOD_FACTS")}><option value="">USDA + fallback</option><option value="USDA">USDA only</option><option value="OPEN_FOOD_FACTS">Open Food Facts</option></Select>
          <Button type="submit" loading={externalLoading}>Search external</Button>
        </form>
        {externalError && <p role="alert" className="mt-4 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{externalError}</p>}
        {importSummary && <p className="mt-4 rounded-xl bg-brand-50 p-3 text-sm text-brand-700">{importSummary}</p>}
        {importDetails.length > 0 && <div className="mt-3 space-y-2">{importDetails.map((entry) => <p key={`${entry.provider}:${entry.externalId}`} className={`rounded-xl p-3 text-sm ${entry.status === "ALREADY_IMPORTED" ? "bg-amber-50 text-amber-700" : "bg-rose-50 text-rose-700"}`}><strong>{entry.name || entry.externalId}</strong>: {entry.message}</p>)}</div>}
        {externalItems.length > 0 && <div className="mt-5 overflow-x-auto"><div className="mb-3 flex items-center justify-between"><p className="text-sm font-semibold text-slate-500">{externalItems.length} external results</p><Button size="sm" disabled={!selectedExternal.size || externalLoading} onClick={() => void importExternal(externalItems.filter((item) => selectedExternal.has(externalKey(item))))}>Import selected ({selectedExternal.size})</Button></div><table className="w-full min-w-[900px] text-left text-sm"><thead className="bg-slate-50 text-xs uppercase tracking-wider text-slate-400"><tr>{["", "Food", "Source", "Calories", "Protein", "Carbs", "Fat", "Status", "Action"].map((heading) => <th key={heading} className="px-3 py-3">{heading}</th>)}</tr></thead><tbody className="divide-y">{externalItems.map((item) => { const key = externalKey(item); const canImport = !item.alreadyImported && item.caloriesPer100g != null && item.proteinPer100g != null && item.carbohydratesPer100g != null && item.fatPer100g != null; return <tr key={key}><td className="px-3 py-3"><input type="checkbox" disabled={!canImport} checked={selectedExternal.has(key)} onChange={(event) => setSelectedExternal((current) => { const next = new Set(current); if (event.target.checked) next.add(key); else next.delete(key); return next; })} /></td><td className="px-3 py-3"><strong>{item.name || "Unnamed food"}</strong><p className="text-xs text-slate-400">{item.externalId}</p></td><td className="px-3 py-3 text-xs">{item.provider === "OPEN_FOOD_FACTS" ? "Open Food Facts" : "USDA"}</td><td className="px-3 py-3">{item.caloriesPer100g ?? "—"}</td><td className="px-3 py-3">{item.proteinPer100g ?? "—"} g</td><td className="px-3 py-3">{item.carbohydratesPer100g ?? "—"} g</td><td className="px-3 py-3">{item.fatPer100g ?? "—"} g</td><td className="px-3 py-3">{item.alreadyImported ? <Badge tone="gray">Already imported</Badge> : canImport ? <Badge tone="green">Ready</Badge> : <Badge tone="rose">Missing data</Badge>}</td><td className="px-3 py-3">{canImport && <Button size="sm" variant="secondary" disabled={externalLoading} onClick={() => void importExternal([item])}>Import</Button>}</td></tr>; })}</tbody></table></div>}
      </Card>
      <Card className="mb-5 p-4">
        <div className="flex flex-col gap-3 sm:flex-row">
          <div className="flex-1"><SearchInput value={query} onChange={setQuery} placeholder="Search food name..." /></div>
          <Button onClick={() => setSubmittedQuery(query.trim())}>Search</Button>
        </div>
      </Card>
      {error && <p role="alert" className="mb-5 rounded-xl bg-rose-50 p-3 text-sm font-medium text-rose-700">{error}</p>}
      {loading ? (
        <div className="space-y-3"><Skeleton className="h-16" /><Skeleton className="h-16" /><Skeleton className="h-16" /></div>
      ) : result.content.length ? (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[900px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wider text-slate-400"><tr>{["Food", "Calories", "Protein", "Carbs", "Fat", "Source", "Status", "Actions"].map((heading) => <th key={heading} className="px-5 py-4">{heading}</th>)}</tr></thead>
              <tbody className="divide-y">
                {result.content.map((food) => <tr key={food.id} className="hover:bg-slate-50">
                  <td className="px-5 py-4"><div className="flex items-center gap-3"><span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-50 text-brand-600"><Apple className="h-4 w-4" /></span><strong>{food.name}</strong></div></td>
                  <td className="px-5">{food.caloriesPer100g} kcal</td><td className="px-5">{food.proteinPer100g} g</td><td className="px-5">{food.carbohydratesPer100g} g</td><td className="px-5">{food.fatPer100g} g</td><td className="px-5 text-xs">{food.sourceProvider === "OPEN_FOOD_FACTS" ? "Open Food Facts" : food.sourceProvider}</td>
                  <td className="px-5"><Badge tone={food.active ? "green" : "gray"}>{food.active ? "Active" : "Inactive"}</Badge></td>
                  <td className="px-5"><div className="flex gap-1"><Button size="sm" variant="ghost" onClick={() => openEdit(food)}><Edit3 className="h-4 w-4" />Edit</Button>{food.sourceProvider !== "INTERNAL" && <Button size="sm" variant="ghost" loading={syncingId === food.id} onClick={() => void syncFood(food)}>Sync</Button>}{food.active && <Button size="sm" variant="ghost" onClick={() => void deactivate(food)}><Trash2 className="h-4 w-4 text-rose-600" />Deactivate</Button>}</div></td>
                </tr>)}
              </tbody>
            </table>
          </div>
          <div className="flex items-center justify-between border-t px-5 py-4 text-sm text-slate-500"><span>{result.totalElements} food{result.totalElements === 1 ? "" : "s"}</span><div className="flex gap-2"><Button size="sm" variant="secondary" disabled={result.page === 0} onClick={() => void load(result.page - 1)}>Previous</Button><Button size="sm" variant="secondary" disabled={result.page + 1 >= result.totalPages} onClick={() => void load(result.page + 1)}>Next</Button></div></div>
        </Card>
      ) : <EmptyState icon={SearchX} title="No foods found" description="Create a food or adjust the search term." actionLabel="Add food" onAction={openCreate} />}
      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title={selected ? "Edit food" : "Add food"}>
        <form onSubmit={(event) => void submit(event)}>
          <div><Label htmlFor="food-name">Food name</Label><Input id="food-name" required maxLength={150} value={form.name} onChange={(event) => updateField("name", event.target.value)} placeholder="e.g. Chicken Breast, Roasted" /></div>
          <div className="mt-4 grid gap-3 sm:grid-cols-2">{numericFields.map((field) => <div key={field.key}><Label htmlFor={field.key}>{field.label}</Label><Input id={field.key} required min={0} step="0.01" type="number" value={form[field.key]} onChange={(event) => updateField(field.key, event.target.value)} /><p className="mt-1 text-xs text-slate-400">{field.unit}</p></div>)}</div>
          <div className="mt-4"><Label htmlFor="food-allergens">Allergen tags</Label><Input id="food-allergens" value={form.allergens} onChange={(event) => updateField("allergens", event.target.value)} placeholder="Comma separated, e.g. peanuts, milk" /><p className="mt-1 text-xs text-slate-400">Used by the meal optimizer to exclude matching foods.</p></div><label className="mt-4 flex items-center gap-2 text-sm font-semibold"><input type="checkbox" checked={form.active} onChange={(event) => updateField("active", event.target.checked)} />Available for users</label>
          <div className="mt-6 flex justify-end gap-2"><Button type="button" variant="secondary" onClick={() => setModalOpen(false)}>Cancel</Button><Button type="submit" loading={saving}>{selected ? "Save changes" : "Create food"}</Button></div>
        </form>
      </Modal>
    </div>
  );
}
