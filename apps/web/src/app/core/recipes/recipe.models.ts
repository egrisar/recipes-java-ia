export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD';

export const DIFFICULTY_LABELS: Record<Difficulty, string> = {
  EASY: 'Facile',
  MEDIUM: 'Moyenne',
  HARD: 'Difficile',
};

export interface CategoryItem {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  sortOrder: number;
}

/** Ingrédient ou unité du référentiel. */
export interface ReferenceItem {
  id: number;
  name: string;
  symbol: string | null;
  status: string;
}

export interface IngredientLineRequest {
  ingredientId: number;
  quantity: number | null;
  unitId: number | null;
  note: string | null;
}

export interface RecipeRequest {
  name: string;
  description: string | null;
  servings: number;
  difficulty: Difficulty;
  preparationMinutes: number | null;
  cookingMinutes: number | null;
  restingMinutes: number | null;
  categoryIds: number[];
  ingredients: IngredientLineRequest[];
  steps: string[];
}

export interface RecipeResponse {
  id: string;
  name: string;
  description: string | null;
  servings: number;
  difficulty: Difficulty;
  preparationMinutes: number | null;
  cookingMinutes: number | null;
  restingMinutes: number | null;
  visibility: string;
  categories: { id: number; name: string }[];
  ingredients: {
    ingredientId: number;
    ingredientName: string;
    quantity: number | null;
    unitId: number | null;
    unitName: string | null;
    note: string | null;
  }[];
  steps: string[];
  updatedAt: string;
}

export interface RecipeSummary {
  id: string;
  name: string;
  difficulty: Difficulty;
  servings: number;
  updatedAt: string;
}

/** Valeurs brutes du formulaire, vers le format attendu par l'API. */
export function toRecipeRequest(value: {
  name: string;
  description: string;
  servings: number;
  difficulty: Difficulty;
  preparationMinutes: number | null;
  cookingMinutes: number | null;
  restingMinutes: number | null;
  categoryIds: number[];
  ingredients: { ingredientId: number | null; quantity: number | null; unitId: number | null; note: string }[];
  steps: string[];
}): RecipeRequest {
  const blankToNull = (text: string) => (text.trim() === '' ? null : text.trim());
  return {
    name: value.name.trim(),
    description: blankToNull(value.description),
    servings: value.servings,
    difficulty: value.difficulty,
    preparationMinutes: value.preparationMinutes,
    cookingMinutes: value.cookingMinutes,
    restingMinutes: value.restingMinutes,
    categoryIds: [...value.categoryIds],
    ingredients: value.ingredients
      .filter((line): line is typeof line & { ingredientId: number } => line.ingredientId !== null)
      .map((line) => ({
        ingredientId: line.ingredientId,
        quantity: line.quantity,
        unitId: line.unitId,
        note: blankToNull(line.note),
      })),
    steps: value.steps.map((step) => step.trim()).filter((step) => step !== ''),
  };
}
