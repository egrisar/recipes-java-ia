import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  IonButton, IonContent, IonHeader, IonInput, IonItem, IonLabel, IonList, IonSelect, IonSelectOption, IonTitle, IonToolbar,
} from '@ionic/angular';
import { CarnetService, SearchResponse } from '../../core/carnet/carnet.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { CategoryItem, DIFFICULTY_LABELS, Difficulty, ReferenceItem } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

/** Recherche dans mon carnet sur Android. Les critères sont dans l'URL. */
@Component({
  selector: 'app-search-page',
  imports: [
    ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonSelect,
    IonSelectOption, IonButton, IonList, IonItem, IonLabel,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Rechercher</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <form [formGroup]="form" (ngSubmit)="apply()">
        <ion-input label="Nom (accents ignorés)" labelPlacement="stacked" formControlName="query"></ion-input>
        <ion-select label="Catégorie" labelPlacement="stacked" formControlName="categoryId">
          <ion-select-option [value]="null">Toutes</ion-select-option>
          @for (c of categories(); track c.id) { <ion-select-option [value]="c.id">{{ c.name }}</ion-select-option> }
        </ion-select>
        <ion-select label="Difficulté" labelPlacement="stacked" formControlName="difficulty">
          <ion-select-option [value]="null">Toutes</ion-select-option>
          @for (key of difficulties; track key) { <ion-select-option [value]="key">{{ labels[key] }}</ion-select-option> }
        </ion-select>
        <ion-input label="Préparation max (min)" labelPlacement="stacked" type="number" formControlName="maxPreparationMinutes"></ion-input>
        <ion-select label="Tri" labelPlacement="stacked" formControlName="sort">
          <ion-select-option value="name">Nom</ion-select-option>
          <ion-select-option value="updated">Dernière modification</ion-select-option>
          <ion-select-option value="servings">Nombre de personnes</ion-select-option>
        </ion-select>
        <ion-button expand="block" type="submit">Rechercher</ion-button>
      </form>

      <ion-select label="Ajouter un ingrédient (tous requis)" labelPlacement="stacked" [formControl]="ingredientPicker"
                  (ionChange)="addIngredient($event.detail.value)">
        @for (i of ingredientOptions(); track i.id) { <ion-select-option [value]="i.id">{{ i.name }}</ion-select-option> }
      </ion-select>
      @if (selectedIngredients().length > 0) {
        <p>Ingrédients : @for (item of selectedIngredients(); track item.id) {
          <a (click)="removeIngredient(item.id)">{{ item.name }} ✕</a>{{ $last ? '' : ', ' }}
        }</p>
      }

      @if (error()) { <p role="alert">{{ error() }}</p> }
      @if (result(); as r) {
        <p role="status">{{ r.totalElements }} recette(s)</p>
        <ion-list>
          @for (recipe of r.items; track recipe.id) {
            <ion-item [routerLink]="['/recettes', recipe.id]" detail="true">
              <ion-label>
                <h2>{{ recipe.name }}</h2>
                <p>{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</p>
              </ion-label>
            </ion-item>
          }
        </ion-list>
        <div class="pager">
          <ion-button fill="outline" [disabled]="r.page === 0" (click)="goTo(r.page - 1)">Précédent</ion-button>
          <span>Page {{ r.page + 1 }} / {{ Math.max(r.totalPages, 1) }}</span>
          <ion-button fill="outline" [disabled]="r.page + 1 >= r.totalPages" (click)="goTo(r.page + 1)">Suivant</ion-button>
        </div>
      }
      <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
    </ion-content>
  `,
  styles: `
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
  protected readonly ingredientPicker = new FormControl<number | null>(null);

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
      this.form.patchValue({ query: params.get('q') ?? '', categoryId: categoryId ? Number(categoryId) : null }, { emitEvent: false });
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
    this.ingredientPicker.setValue(null);
    if (id === null) return;
    const item = this.ingredientOptions().find((i) => i.id === id);
    if (item && !this.selectedIngredients().some((s) => s.id === id)) {
      this.selectedIngredients.update((list) => [...list, item]);
      this.apply();
    }
  }

  protected removeIngredient(id: number): void {
    this.selectedIngredients.update((list) => list.filter((i) => i.id !== id));
    this.apply();
  }

  private load(page: number): void {
    const params = this.route.snapshot.queryParamMap;
    this.carnet.search({
      query: params.get('q') ?? '',
      categoryId: params.get('categoryId') ? Number(params.get('categoryId')) : null,
      difficulty: (params.get('difficulty') as Difficulty | null) ?? null,
      maxPreparationMinutes: params.get('maxPreparationMinutes') ? Number(params.get('maxPreparationMinutes')) : null,
      ingredientIds: this.selectedIngredients().map((i) => i.id),
      sort: (params.get('sort') as 'name' | 'updated' | 'servings' | null) ?? 'name',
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
