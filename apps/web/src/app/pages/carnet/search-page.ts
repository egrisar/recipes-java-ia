import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CarnetService, SearchResponse } from '../../core/carnet/carnet.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { CategoryItem, DIFFICULTY_LABELS, Difficulty, ReferenceItem } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

/** Recherche dans mon carnet : filtres, tri et pagination. Les critères sont dans l'URL. */
@Component({
  selector: 'app-search-page',
  imports: [ReactiveFormsModule, FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Rechercher dans mon carnet</h1>
    <form [formGroup]="form" (ngSubmit)="apply()">
      <label>
        Nom de la recette (accents ignorés)
        <input formControlName="query" />
      </label>
      <div class="grid">
        <label>
          Catégorie
          <select formControlName="categoryId">
            <option [ngValue]="null">Toutes</option>
            @for (c of categories(); track c.id) { <option [ngValue]="c.id">{{ c.name }}</option> }
          </select>
        </label>
        <label>
          Difficulté
          <select formControlName="difficulty">
            <option [ngValue]="null">Toutes</option>
            @for (key of difficulties; track key) { <option [ngValue]="key">{{ labels[key] }}</option> }
          </select>
        </label>
        <label>
          Préparation max (min)
          <input type="number" formControlName="maxPreparationMinutes" min="0" />
        </label>
        <label>
          Tri
          <select formControlName="sort">
            <option value="name">Nom</option>
            <option value="updated">Dernière modification</option>
            <option value="servings">Nombre de personnes</option>
          </select>
        </label>
      </div>
      <label>
        Ingrédient (tous les ingrédients ajoutés doivent être présents)
        <select [ngModel]="null" (ngModelChange)="addIngredient($event)" [ngModelOptions]="{ standalone: true }">
          <option [ngValue]="null">Ajouter un ingrédient…</option>
          @for (i of ingredientOptions(); track i.id) { <option [ngValue]="i.id">{{ i.name }}</option> }
        </select>
      </label>
      @for (item of selectedIngredients(); track item.id) {
        <span class="chip">{{ item.name }} <button type="button" class="secondary" (click)="removeIngredient(item.id)" aria-label="Retirer">✕</button></span>
      }
      <button type="submit">Rechercher</button>
    </form>

    @if (error()) { <p role="alert">{{ error() }}</p> }
    @if (result(); as r) {
      <p role="status">{{ r.totalElements }} recette(s)</p>
      <ul class="results">
        @for (recipe of r.items; track recipe.id) {
          <li><a [routerLink]="['/recettes', recipe.id]">{{ recipe.name }}</a> <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span></li>
        }
      </ul>
      <nav class="pager">
        <button type="button" class="secondary" [disabled]="r.page === 0" (click)="goTo(r.page - 1)">← Précédent</button>
        <span>Page {{ r.page + 1 }} / {{ Math.max(r.totalPages, 1) }}</span>
        <button type="button" class="secondary" [disabled]="r.page + 1 >= r.totalPages" (click)="goTo(r.page + 1)">Suivant →</button>
      </nav>
    }
  `,
  styles: `
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr)); gap: var(--space-3); }
    .chip { display: inline-flex; gap: 0.25rem; align-items: center; margin: 0 0.4rem 0.4rem 0; padding: 0.2rem 0.6rem; border-radius: 999px; background: rgba(54, 44, 40, 0.08); }
    .chip button { padding: 0 0.3rem; margin: 0; }
    .results { list-style: none; padding: 0; }
    .results li { padding: 0.6rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { color: var(--color-muted); font-size: 0.9rem; }
    .pager { display: flex; justify-content: space-between; align-items: center; margin-top: 1rem; }
  `,
})
export class SearchPage {
  private readonly carnet = inject(CarnetService);
  private readonly recipes = inject(RecipeService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly Math = Math;
  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly difficulties = Object.keys(DIFFICULTY_LABELS) as Difficulty[];
  protected readonly categories = signal<CategoryItem[]>([]);
  protected readonly ingredientOptions = signal<ReferenceItem[]>([]);
  protected readonly selectedIngredients = signal<ReferenceItem[]>([]);
  protected readonly result = signal<SearchResponse | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly form = new FormGroup({
    query: new FormControl('', { nonNullable: true }),
    categoryId: new FormControl<number | null>(null),
    difficulty: new FormControl<Difficulty | null>(null),
    maxPreparationMinutes: new FormControl<number | null>(null),
    sort: new FormControl<'name' | 'updated' | 'servings'>('name', { nonNullable: true }),
  });

  constructor() {
    this.recipes.categories().subscribe((list) => this.categories.set(list));
    this.recipes.ingredients().subscribe((list) => this.ingredientOptions.set(list));

    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const categoryId = params.get('categoryId');
      this.form.patchValue({
        query: params.get('q') ?? '',
        categoryId: categoryId ? Number(categoryId) : null,
      }, { emitEvent: false });
      this.load(Number(params.get('page') ?? 0));
    });
  }

  protected apply(): void {
    const value = this.form.getRawValue();
    this.router.navigate(['/recherche'], {
      queryParams: {
        q: value.query || null,
        categoryId: value.categoryId,
        difficulty: value.difficulty,
        maxPreparationMinutes: value.maxPreparationMinutes,
        sort: value.sort,
      },
    });
  }

  protected goTo(page: number): void {
    this.router.navigate([], { relativeTo: this.route, queryParams: { page }, queryParamsHandling: 'merge' });
  }

  protected addIngredient(id: number | null): void {
    if (id === null) return;
    const item = this.ingredientOptions().find((i) => i.id === id);
    if (item && !this.selectedIngredients().some((s) => s.id === id)) {
      this.selectedIngredients.update((list) => [...list, item]);
    }
  }

  protected removeIngredient(id: number): void {
    this.selectedIngredients.update((list) => list.filter((i) => i.id !== id));
  }

  private load(page: number): void {
    const params = this.route.snapshot.queryParamMap;
    const value = this.form.getRawValue();
    this.carnet.search({
      query: params.get('q') ?? '',
      categoryId: params.get('categoryId') ? Number(params.get('categoryId')) : null,
      difficulty: (params.get('difficulty') as Difficulty | null) ?? null,
      maxPreparationMinutes: params.get('maxPreparationMinutes') ? Number(params.get('maxPreparationMinutes')) : null,
      ingredientIds: this.selectedIngredients().map((i) => i.id),
      sort: (params.get('sort') as 'name' | 'updated' | 'servings' | null) ?? value.sort,
      page,
      size: 20,
    }).subscribe({
      next: (response) => {
        this.error.set(null);
        this.result.set(response);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
