import { describe, expect, it } from 'vitest';
import { nextStep, previousStep, toggleChecked } from './cooking-steps';

describe('mode cuisine : navigation et cases à cocher', () => {
  it('ne dépasse jamais la dernière étape ni la première', () => {
    expect(nextStep(0, 3)).toBe(1);
    expect(nextStep(2, 3)).toBe(2);
    expect(previousStep(0, 3)).toBe(0);
    expect(previousStep(2, 3)).toBe(1);
    expect(nextStep(0, 0)).toBe(0);
  });

  it('coche et décoche un ingrédient sans modifier l\'ensemble précédent', () => {
    const first = toggleChecked(new Set(), 1);
    const second = toggleChecked(first, 3);
    expect([...second].sort()).toEqual([1, 3]);
    expect([...first]).toEqual([1]);
    expect([...toggleChecked(second, 1)]).toEqual([3]);
  });
});
