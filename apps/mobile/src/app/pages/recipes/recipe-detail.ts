import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonTitle, IonToolbar } from '@ionic/angular';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

@Component({
  selector: 'app-recipe-detail',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Recette</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (recipe(); as r) {
        <h1>{{ r.name }}</h1>
        @if (photoUrl()) {
          <img class="photo" [src]="photoUrl()" [alt]="'Photo : ' + r.name" />
        }
        <p class="meta">{{ labels[r.difficulty] }} · {{ r.servings }} pers.</p>
        @if (r.description) { <p>{{ r.description }}</p> }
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
        <ol>
          @for (step of r.steps; track $index) { <li>{{ step }}</li> }
        </ol>
        <ion-button expand="block" [routerLink]="['/recettes', r.id, 'modifier']">Modifier</ion-button>
        <ion-button expand="block" fill="outline" (click)="remove()">Supprimer</ion-button>
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
    </ion-content>
  `,
  styles: `
    .photo { display: block; width: 100%; max-height: 16rem; object-fit: cover; border-radius: 14px; margin-bottom: 1rem; }
    .meta { color: var(--ion-color-step-500); }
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
