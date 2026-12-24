import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CarnetService } from '../../core/carnet/carnet.service';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-preferred-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mes préférées</h1>
    @if (loading()) {
      <p role="status">Chargement…</p>
    } @else if (recipes().length === 0) {
      <p>Aucune recette préférée. Ouvrez une recette et marquez-la comme préférée.</p>
    } @else {
      <ul class="results">
        @for (recipe of recipes(); track recipe.id) {
          <li><a [routerLink]="['/recettes', recipe.id]">{{ recipe.name }}</a> <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span></li>
        }
      </ul>
    }
    <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
  `,
  styles: `
    .results { list-style: none; padding: 0; }
    .results li { padding: 0.6rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { color: var(--color-muted); font-size: 0.9rem; }
  `,
})
export class PreferredPage {
  private readonly carnet = inject(CarnetService);
  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly loading = signal(true);

  constructor() {
    this.carnet.preferred().subscribe({
      next: (list) => {
        this.recipes.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
