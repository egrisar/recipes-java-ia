import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  IonButton,
  IonCheckbox,
  IonContent,
  IonHeader,
  IonInput,
  IonSelect,
  IonSelectOption,
  IonTextarea,
  IonTitle,
  IonToolbar,
} from '@ionic/angular';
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

/** Création et modification d'une recette sur Android. */
@Component({
  selector: 'app-recipe-edit',
  imports: [
    ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonTextarea,
    IonSelect, IonSelectOption, IonCheckbox, IonButton,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>{{ editing() ? 'Modifier' : 'Nouvelle recette' }}</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <form [formGroup]="form" (ngSubmit)="submit()">
        <ion-input label="Nom de la recette" labelPlacement="stacked" formControlName="name" maxlength="150"></ion-input>
        <ion-textarea label="Description (facultatif)" labelPlacement="stacked" formControlName="description" [autoGrow]="true"></ion-textarea>

        <h3>Catégories (au moins une)</h3>
        @for (category of categories(); track category.id) {
          <ion-checkbox [checked]="isCategorySelected(category.id)"
                        (ionChange)="toggleCategory(category.id, $event.detail.checked)">{{ category.name }}</ion-checkbox>
        }

        <ion-input label="Pour (personnes)" labelPlacement="stacked" type="number" formControlName="servings"></ion-input>
        <ion-select label="Difficulté" labelPlacement="stacked" formControlName="difficulty">
          @for (key of difficulties; track key) {
            <ion-select-option [value]="key">{{ labels[key] }}</ion-select-option>
          }
        </ion-select>
        <ion-input label="Préparation (min)" labelPlacement="stacked" type="number" formControlName="preparationMinutes"></ion-input>
        <ion-input label="Cuisson (min)" labelPlacement="stacked" type="number" formControlName="cookingMinutes"></ion-input>

        <h3>Ingrédients</h3>
        <div formArrayName="ingredients">
          @for (line of ingredients.controls; track $index; let i = $index) {
            <div class="line" [formGroupName]="i">
              <ion-select label="Ingrédient" labelPlacement="stacked" formControlName="ingredientId">
                @for (item of ingredientOptions(); track item.id) {
                  <ion-select-option [value]="item.id">{{ item.name }}</ion-select-option>
                }
              </ion-select>
              <ion-input label="Quantité" labelPlacement="stacked" type="number" formControlName="quantity"></ion-input>
              <ion-select label="Unité" labelPlacement="stacked" formControlName="unitId">
                @for (unit of unitOptions(); track unit.id) {
                  <ion-select-option [value]="unit.id">{{ unit.name }}</ion-select-option>
                }
              </ion-select>
              <ion-button fill="clear" color="danger" (click)="removeIngredient(i)">Retirer</ion-button>
            </div>
          }
        </div>
        <ion-button expand="block" fill="outline" (click)="addIngredient()">+ Ajouter un ingrédient</ion-button>

        <ion-input label="Ingrédient absent de la liste ?" labelPlacement="stacked" [value]="proposal()"
                   (ionInput)="proposal.set($any($event).detail.value ?? '')"></ion-input>
        <ion-button expand="block" fill="outline" (click)="proposeIngredient()" [disabled]="!proposal().trim()">Proposer</ion-button>

        <h3>Étapes</h3>
        <div formArrayName="steps">
          @for (step of steps.controls; track $index; let i = $index) {
            <div class="line">
              <ion-textarea [label]="'Étape ' + (i + 1)" labelPlacement="stacked" [formControl]="step" [autoGrow]="true"></ion-textarea>
              <ion-button fill="clear" color="danger" (click)="removeStep(i)">Retirer</ion-button>
            </div>
          }
        </div>
        <ion-button expand="block" fill="outline" (click)="addStep()">+ Ajouter une étape</ion-button>

        @if (editing()) {
          <h3>Photo</h3>
          <input type="file" accept="image/jpeg,image/png" (change)="onPhotoChosen($event)" aria-label="Choisir une photo" />
        }

        @if (error()) { <p role="alert">{{ error() }}</p> }
        @if (message()) { <p role="status">{{ message() }}</p> }
        <ion-button expand="block" type="submit" [disabled]="busy()">Enregistrer</ion-button>
      </form>
      <p><a routerLink="/mes-recettes">← Annuler</a></p>
    </ion-content>
  `,
  styles: `
    .line { display: grid; grid-template-columns: 1fr auto; align-items: center; gap: 0.25rem; }
    h3 { margin-top: 1.25rem; }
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
    servings: new FormControl(4, { nonNullable: true, validators: [Validators.required, Validators.min(1), Validators.max(50)] }),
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

  /** Proposition d'un ingrédient absent : utilisable par moi tout de suite, en attente de validation. */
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
