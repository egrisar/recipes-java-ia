/** Logique pure du mode cuisine : bornes de navigation entre les étapes. */
export function nextStep(current: number, total: number): number {
  if (total <= 0) return 0;
  return Math.min(current + 1, total - 1);
}

export function previousStep(current: number, total: number): number {
  if (total <= 0) return 0;
  return Math.max(current - 1, 0);
}

/** Ensemble des ingrédients cochés (état local à la session, jamais enregistré). */
export function toggleChecked(checked: ReadonlySet<number>, index: number): Set<number> {
  const next = new Set(checked);
  if (next.has(index)) next.delete(index);
  else next.add(index);
  return next;
}
