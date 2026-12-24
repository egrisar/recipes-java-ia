import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IonContent, IonHeader, IonItem, IonLabel, IonList, IonTitle, IonToolbar } from '@ionic/angular';
import { CommunityService } from '../../core/community/community.service';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-favorites-page',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonList, IonItem, IonLabel],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mes favoris</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (recipes().length === 0) {
        <p>Aucun favori. Trouvez des recettes dans <a routerLink="/communaute">Découvrir</a>.</p>
      }
      <ion-list>
        @for (recipe of recipes(); track recipe.id) {
          <ion-item [routerLink]="['/communaute/recettes', recipe.id]" detail="true">
            <ion-label><h2>{{ recipe.name }}</h2><p>{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</p></ion-label>
          </ion-item>
        }
      </ion-list>
    </ion-content>
  `,
})
export class FavoritesPage {
  private readonly community = inject(CommunityService);
  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipes = signal<RecipeSummary[]>([]);

  constructor() {
    this.community.myFavorites().subscribe((list) => this.recipes.set(list));
  }
}
