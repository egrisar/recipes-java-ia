import { describe, expect, it } from 'vitest';
import { toRecipeRequest } from './recipe.models';

describe('toRecipeRequest', () => {
  it('nettoie les champs : espaces retirés, description vide en null, lignes sans ingrédient écartées', () => {
    const request = toRecipeRequest({
      name: '  Crêpes  ',
      description: '   ',
      servings: 4,
      difficulty: 'EASY',
      preparationMinutes: 10,
      cookingMinutes: null,
      restingMinutes: null,
      categoryIds: [3],
      ingredients: [
        { ingredientId: 1, quantity: 2, unitId: 9, note: '  ' },
        { ingredientId: null, quantity: null, unitId: null, note: '' },
      ],
      steps: ['  Mélanger  ', '   '],
    });

    expect(request.name).toBe('Crêpes');
    expect(request.description).toBeNull();
    expect(request.ingredients).toEqual([{ ingredientId: 1, quantity: 2, unitId: 9, note: null }]);
    expect(request.steps).toEqual(['Mélanger']);
  });
});
