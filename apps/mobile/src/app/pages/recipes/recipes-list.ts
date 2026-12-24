import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IonButton, IonChip, IonContent, IonHeader, IonItem, IonLabel, IonList, IonTitle, IonToolbar } from '@ionic/angular';
import { CategoryItem, DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

@Component({
  selector: 'app-recipes-list',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonList, IonItem, IonLabel, IonButton, IonChip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mes recettes</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <ion-button expand="block" routerLink="/recettes/nouvelle">+ Nouvelle recette</ion-button>
      <ion-button expand="block" fill="outline" routerLink="/recherche">Rechercher</ion-button>
      <ion-button expand="block" fill="outline" routerLink="/preferees">Mes préférées</ion-button>
      <ion-button expand="block" fill="outline" routerLink="/communaute">Découvrir</ion-button>
      <ion-button expand="block" fill="outline" routerLink="/favoris">Mes favoris</ion-button>
      <div class="categories">
        @for (c of categories(); track c.id) {
          <ion-chip [routerLink]="['/recherche']" [queryParams]="{ categoryId: c.id }">{{ c.name }}</ion-chip>
        }
      </div>
      @if (loading()) {
        <p role="status">Chargement…</p>
      } @else if (recipes().length === 0) {
        <p>Vous n'avez pas encore de recette. Commencez par la première !</p>
      } @else {
        <ion-list>
          @for (recipe of recipes(); track recipe.id) {
            <ion-item [routerLink]="['/recettes', recipe.id]" detail="true">
              <ion-label>
                <h2>{{ recipe.name }}</h2>
                <p>{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</p>
              </ion-label>
            </ion-item>
          }
        </ion-list>
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
    </ion-content>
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
