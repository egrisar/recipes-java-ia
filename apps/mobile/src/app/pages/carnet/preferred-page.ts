import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IonContent, IonHeader, IonItem, IonLabel, IonList, IonTitle, IonToolbar } from '@ionic/angular';
import { CarnetService } from '../../core/carnet/carnet.service';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-preferred-page',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonList, IonItem, IonLabel],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mes préférées</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (loading()) {
        <p role="status">Chargement…</p>
      } @else if (recipes().length === 0) {
        <p>Aucune recette préférée. Ouvrez une recette et marquez-la comme préférée.</p>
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
      <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
    </ion-content>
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
