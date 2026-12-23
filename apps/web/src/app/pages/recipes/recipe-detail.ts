import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-recipe-detail',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (recipe(); as r) {
      <h1>{{ r.name }}</h1>
      @if (photoUrl()) {
        <img class="photo" [src]="photoUrl()" [alt]="'Photo : ' + r.name" />
      }
      <p class="meta">
        {{ labels[r.difficulty] }} · {{ r.servings }} pers.
        @if (r.preparationMinutes !== null) { · préparation {{ r.preparationMinutes }} min }
        @if (r.cookingMinutes !== null) { · cuisson {{ r.cookingMinutes }} min }
      </p>
      @if (r.description) {
        <p>{{ r.description }}</p>
      }
      <h2>Ingrédients</h2>
      <ul>
        @for (line of r.ingredients; track $index) {
          <li>
            @if (line.quantity !== null) { {{ line.quantity }} }
            @if (line.unitName) { {{ line.unitName }} }
            {{ line.ingredientName }}
            @if (line.note) { <em>({{ line.note }})</em> }
          </li>
        }
      </ul>
      <h2>Étapes</h2>
      <ol class="steps">
        @for (step of r.steps; track $index) {
          <li>{{ step }}</li>
        }
      </ol>
      <div class="actions">
        <a [routerLink]="['/recettes', r.id, 'modifier']">Modifier</a>
        <button type="button" class="secondary" (click)="remove()">Supprimer</button>
      </div>
    }
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
  `,
  styles: `
    .photo {
      display: block;
      width: 100%;
      max-height: 22rem;
      object-fit: cover;
      border-radius: var(--radius-md);
      margin-bottom: var(--space-4);
    }
    .meta {
      color: var(--color-muted);
    }
    .steps li {
      margin-bottom: var(--space-3);
    }
    .actions {
      display: flex;
      align-items: center;
      gap: var(--space-4);
      margin-top: var(--space-6);
    }
  `,
})
export class RecipeDetail implements OnInit {
  private readonly recipes = inject(RecipeService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipe = signal<RecipeResponse | null>(null);
  protected readonly photoUrl = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  private id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id') ?? '';
    this.recipes.get(this.id).subscribe({
      next: (recipe) => {
        this.recipe.set(recipe);
        this.loadPhoto();
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    this.destroyRef.onDestroy(() => this.revokePhoto());
  }

  /** Une recette sans photo répond 404 : on n'affiche simplement rien. */
  private loadPhoto(): void {
    this.recipes.photo(this.id, 'full').pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (blob) => {
        this.revokePhoto();
        this.photoUrl.set(URL.createObjectURL(blob));
      },
      error: () => this.photoUrl.set(null),
    });
  }

  protected remove(): void {
    if (!window.confirm('Supprimer cette recette ? Cette action est définitive.')) {
      return;
    }
    this.recipes.remove(this.id).subscribe({
      next: () => this.router.navigate(['/mes-recettes']),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  private revokePhoto(): void {
    const url = this.photoUrl();
    if (url) {
      URL.revokeObjectURL(url);
    }
  }
}
