import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CategoryItem, DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

@Component({
  selector: 'app-recipes-list',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mes recettes</h1>
    <p>
      <a routerLink="/recettes/nouvelle">+ Nouvelle recette</a> ·
      <a routerLink="/recherche">Rechercher</a> ·
      <a routerLink="/preferees">Mes préférées</a>
    </p>
    <nav class="categories" aria-label="Catégories">
      @for (c of categories(); track c.id) {
        <a class="chip" [routerLink]="['/recherche']" [queryParams]="{ categoryId: c.id }">{{ c.name }}</a>
      }
    </nav>
    @if (loading()) {
      <p role="status">Chargement…</p>
    } @else if (recipes().length === 0) {
      <p>Vous n'avez pas encore de recette. Commencez par la première !</p>
    } @else {
      <ul class="recipe-list">
        @for (recipe of recipes(); track recipe.id) {
          <li>
            <a [routerLink]="['/recettes', recipe.id]">{{ recipe.name }}</a>
            <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span>
          </li>
        }
      </ul>
    }
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
  `,
  styles: `
    .categories { display: flex; flex-wrap: wrap; gap: 0.4rem; margin-bottom: 1rem; }
    .chip { padding: 0.25rem 0.7rem; border-radius: 999px; background: rgba(219, 84, 97, 0.12); border-bottom: none; }
    .recipe-list {
      list-style: none;
      padding: 0;
      margin: 0;
    }
    .recipe-list li {
      display: flex;
      justify-content: space-between;
      align-items: baseline;
      gap: 1rem;
      padding: 0.9rem 0;
      border-bottom: 1px solid var(--color-border);
    }
    .meta {
      color: var(--color-muted);
      font-size: 0.9rem;
    }
  `,
})
export class RecipesList {
  private readonly recipes$ = inject(RecipeService);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly categories = signal<CategoryItem[]>([]);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.recipes$.categories().subscribe((list) => this.categories.set(list));
    this.recipes$.mine().subscribe({
      next: (list) => {
        this.recipes.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Impossible de charger vos recettes.');
      },
    });
  }
}
