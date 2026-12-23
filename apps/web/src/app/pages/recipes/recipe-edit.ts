import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import {
  FormArray,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import {
  CategoryItem,
  DIFFICULTY_LABELS,
  Difficulty,
  ReferenceItem,
  toRecipeRequest,
} from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

interface IngredientLine {
  ingredientId: FormControl<number | null>;
  quantity: FormControl<number | null>;
  unitId: FormControl<number | null>;
  note: FormControl<string>;
}

/** Création et modification d'une recette. */
@Component({
  selector: 'app-recipe-edit',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>{{ editing() ? 'Modifier la recette' : 'Nouvelle recette' }}</h1>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>
        Nom de la recette
        <input formControlName="name" maxlength="150" />
      </label>
      <label>
        Description (facultatif)
        <textarea formControlName="description" rows="3" maxlength="2000"></textarea>
      </label>

      <fieldset>
        <legend>Catégories (au moins une)</legend>
        @for (category of categories(); track category.id) {
          <label class="inline">
            <input type="checkbox" [checked]="isCategorySelected(category.id)"
                   (change)="toggleCategory(category.id, $any($event.target).checked)" />
            {{ category.name }}
          </label>
        }
      </fieldset>

      <div class="grid">
        <label>
          Pour
          <input type="number" formControlName="servings" min="1" max="50" />
        </label>
        <label>
          Difficulté
          <select formControlName="difficulty">
            @for (key of difficulties; track key) {
              <option [value]="key">{{ labels[key] }}</option>
            }
          </select>
        </label>
        <label>
          Préparation (min)
          <input type="number" formControlName="preparationMinutes" min="0" />
        </label>
        <label>
          Cuisson (min)
          <input type="number" formControlName="cookingMinutes" min="0" />
        </label>
      </div>

      <fieldset formArrayName="ingredients">
        <legend>Ingrédients</legend>
        @for (line of ingredients.controls; track $index; let i = $index) {
          <div class="row" [formGroupName]="i">
            <select formControlName="ingredientId" aria-label="Ingrédient">
              <option [ngValue]="null">Choisir…</option>
              @for (item of ingredientOptions(); track item.id) {
                <option [ngValue]="item.id">{{ item.name }}</option>
              }
            </select>
            <input type="number" formControlName="quantity" placeholder="Quantité" min="0" step="any" aria-label="Quantité" />
            <select formControlName="unitId" aria-label="Unité">
              <option [ngValue]="null">Sans unité</option>
              @for (unit of unitOptions(); track unit.id) {
                <option [ngValue]="unit.id">{{ unit.name }}</option>
              }
            </select>
            <button type="button" class="secondary" (click)="removeIngredient(i)" aria-label="Retirer l'ingrédient">✕</button>
          </div>
        }
      </fieldset>
      <button type="button" class="secondary" (click)="addIngredient()">+ Ajouter un ingrédient</button>

      <div class="propose">
        <input [value]="proposal()" (input)="proposal.set($any($event.target).value)"
               placeholder="Ingrédient absent de la liste ?" aria-label="Proposer un ingrédient" />
        <button type="button" class="secondary" (click)="proposeIngredient()" [disabled]="!proposal().trim()">Proposer</button>
      </div>

      <fieldset formArrayName="steps">
        <legend>Étapes</legend>
        @for (step of steps.controls; track $index; let i = $index) {
          <div class="step">
            <span class="index">{{ i + 1 }}</span>
            <textarea [formControl]="step" rows="2" [attr.aria-label]="'Étape ' + (i + 1)"></textarea>
            <button type="button" class="secondary" (click)="removeStep(i)" aria-label="Retirer l'étape">✕</button>
          </div>
        }
      </fieldset>
      <button type="button" class="secondary" (click)="addStep()">+ Ajouter une étape</button>

      @if (editing()) {
        <fieldset>
          <legend>Photo</legend>
          <input type="file" accept="image/jpeg,image/png" (change)="onPhotoChosen($event)"
                 aria-label="Choisir une photo" />
          <p class="hint">JPEG ou PNG, 5 Mo maximum.</p>
        </fieldset>
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      @if (message()) {
        <p role="status">{{ message() }}</p>
      }
      <button type="submit" [disabled]="busy()">Enregistrer</button>
    </form>
    <p><a routerLink="/mes-recettes">← Annuler</a></p>
  `,
  styles: `
    fieldset {
      border: none;
      padding: 0;
      margin: var(--space-6) 0 var(--space-3);
    }
    legend {
      font-weight: 600;
      margin-bottom: var(--space-3);
    }
    .inline {
      display: inline-flex;
      align-items: center;
      gap: var(--space-2);
      margin-right: var(--space-4);
    }
    .inline input {
      width: auto;
      margin: 0;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr));
      gap: var(--space-3);
    }
    .row {
      display: grid;
      grid-template-columns: 2fr 1fr 1.2fr auto;
      gap: var(--space-2);
      align-items: center;
    }
    .row select, .row input {
      margin-top: 0;
    }
    .step {
      display: grid;
      grid-template-columns: auto 1fr auto;
      gap: var(--space-2);
      align-items: start;
      margin-bottom: var(--space-3);
    }
    .index {
      display: grid;
      place-items: center;
      width: 2rem;
      height: 2rem;
      margin-top: var(--space-2);
      border-radius: 999px;
      background: var(--color-accent-strong);
      color: var(--color-paper);
      font-weight: 600;
    }
    .propose {
      display: flex;
      gap: var(--space-2);
      margin: var(--space-4) 0;
    }
    .propose input {
      margin-top: 0;
    }
    .hint {
      color: var(--color-muted);
      font-size: 0.9rem;
    }
  `,
})
export class RecipeEdit implements OnInit {
  private readonly recipes = inject(RecipeService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly difficulties = Object.keys(DIFFICULTY_LABELS) as Difficulty[];
  protected readonly editing = signal(false);
  protected readonly categories = signal<CategoryItem[]>([]);
  protected readonly ingredientOptions = signal<ReferenceItem[]>([]);
  protected readonly unitOptions = signal<ReferenceItem[]>([]);
  protected readonly proposal = signal('');
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);
  private recipeId: string | null = null;

  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(2), Validators.maxLength(150)],
    }),
    description: new FormControl('', { nonNullable: true }),
    servings: new FormControl(4, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(50)],
    }),
    difficulty: new FormControl<Difficulty>('EASY', { nonNullable: true }),
    preparationMinutes: new FormControl<number | null>(null),
    cookingMinutes: new FormControl<number | null>(null),
    restingMinutes: new FormControl<number | null>(null),
    categoryIds: new FormControl<number[]>([], { nonNullable: true }),
    ingredients: new FormArray<FormGroup<IngredientLine>>([]),
    steps: new FormArray<FormControl<string>>([]),
  });

  get ingredients(): FormArray<FormGroup<IngredientLine>> {
    return this.form.controls.ingredients;
  }

  get steps(): FormArray<FormControl<string>> {
    return this.form.controls.steps;
  }

  ngOnInit(): void {
    this.recipes.categories().subscribe((list) => this.categories.set(list));
    this.recipes.ingredients().subscribe((list) => this.ingredientOptions.set(list));
    this.recipes.units().subscribe((list) => this.unitOptions.set(list));

    this.recipeId = this.route.snapshot.paramMap.get('id');
    if (this.recipeId) {
      this.editing.set(true);
      this.recipes.get(this.recipeId).subscribe((recipe) => {
        this.form.patchValue({
          name: recipe.name,
          description: recipe.description ?? '',
          servings: recipe.servings,
          difficulty: recipe.difficulty,
          preparationMinutes: recipe.preparationMinutes,
          cookingMinutes: recipe.cookingMinutes,
          restingMinutes: recipe.restingMinutes,
          categoryIds: recipe.categories.map((c) => c.id),
        });
        recipe.ingredients.forEach((line) =>
          this.ingredients.push(this.newIngredient(line.ingredientId, line.quantity, line.unitId, line.note ?? '')),
        );
        recipe.steps.forEach((step) => this.steps.push(new FormControl(step, { nonNullable: true })));
      });
    }
  }

  protected isCategorySelected(id: number): boolean {
    return this.form.controls.categoryIds.value.includes(id);
  }

  protected toggleCategory(id: number, checked: boolean): void {
    const current = this.form.controls.categoryIds.value.filter((c) => c !== id);
    this.form.controls.categoryIds.setValue(checked ? [...current, id] : current);
  }

  protected addIngredient(): void {
    this.ingredients.push(this.newIngredient(null, null, null, ''));
  }

  protected removeIngredient(index: number): void {
    this.ingredients.removeAt(index);
  }

  protected addStep(): void {
    this.steps.push(new FormControl('', { nonNullable: true }));
  }

  protected removeStep(index: number): void {
    this.steps.removeAt(index);
  }

  /** Propose un ingrédient absent : il devient utilisable par moi tout de suite, en attente de validation. */
  protected proposeIngredient(): void {
    const name = this.proposal().trim();
    if (!name) {
      return;
    }
    this.recipes.createIngredient(name).subscribe({
      next: (item) => {
        this.ingredientOptions.update((list) =>
          list.some((i) => i.id === item.id) ? list : [...list, item].sort((a, b) => a.name.localeCompare(b.name)),
        );
        this.ingredients.push(this.newIngredient(item.id, null, null, ''));
        this.proposal.set('');
        this.message.set(item.status === 'PENDING'
          ? `« ${item.name} » est ajouté. Il sera visible des autres membres après validation.`
          : null);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  /** Envoi immédiat de la photo, indépendant de l'enregistrement du formulaire. */
  protected onPhotoChosen(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file || !this.recipeId) {
      return;
    }
    this.error.set(null);
    this.recipes.uploadPhoto(this.recipeId, file).subscribe({
      next: () => this.message.set('Photo enregistrée.'),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected submit(): void {
    this.error.set(null);
    this.message.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Vérifiez les champs signalés.');
      return;
    }
    if (this.form.controls.categoryIds.value.length === 0) {
      this.error.set('Choisissez au moins une catégorie.');
      return;
    }
    if (this.ingredients.length === 0 || this.ingredients.controls.some((g) => g.controls.ingredientId.value === null)) {
      this.error.set('Ajoutez au moins un ingrédient, et choisissez-le dans la liste.');
      return;
    }
    if (this.steps.controls.every((s) => s.value.trim() === '')) {
      this.error.set('Ajoutez au moins une étape.');
      return;
    }

    const body = toRecipeRequest({ ...this.form.getRawValue(), steps: this.steps.controls.map((s) => s.value) });
    this.busy.set(true);
    const request = this.recipeId ? this.recipes.update(this.recipeId, body) : this.recipes.create(body);
    request.subscribe({
      next: (saved) => this.router.navigate(['/recettes', saved.id]),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }

  private newIngredient(
    ingredientId: number | null,
    quantity: number | null,
    unitId: number | null,
    note: string,
  ): FormGroup<IngredientLine> {
    return new FormGroup<IngredientLine>({
      ingredientId: new FormControl<number | null>(ingredientId),
      quantity: new FormControl<number | null>(quantity),
      unitId: new FormControl<number | null>(unitId),
      note: new FormControl(note, { nonNullable: true }),
    });
  }
}
