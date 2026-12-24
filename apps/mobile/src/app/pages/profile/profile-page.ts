import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { IonContent, IonHeader, IonItem, IonLabel, IonList, IonTitle, IonToolbar } from '@ionic/angular';
import { CommunityService, ProfilePublic } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-profile-page',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonList, IonItem, IonLabel],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Profil</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (profile(); as p) {
        <h1>{{ p.pseudo }}</h1>
        @if (p.countryName) { <p>{{ p.countryName }}</p> }
        @if (p.biography) { <p>{{ p.biography }}</p> }
        <h2>Recettes publiques</h2>
        @if (recipes().length === 0) { <p>Aucune recette publique pour le moment.</p> }
        <ion-list>
          @for (recipe of recipes(); track recipe.id) {
            <ion-item [routerLink]="['/communaute/recettes', recipe.id]" detail="true">
              <ion-label><h2>{{ recipe.name }}</h2><p>{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</p></ion-label>
            </ion-item>
          }
        </ion-list>
      }
      @if (error()) { <p role="alert">{{ error() }}</p> }
    </ion-content>
  `,
})
export class ProfilePage implements OnInit {
  private readonly community = inject(CommunityService);
  private readonly route = inject(ActivatedRoute);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly profile = signal<ProfilePublic | null>(null);
  protected readonly recipes = signal<RecipeSummary[]>([]);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    const pseudo = this.route.snapshot.paramMap.get('pseudo') ?? '';
    this.community.profile(pseudo).subscribe({
      next: (p) => this.profile.set(p),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    this.community.profileRecipes(pseudo).subscribe((list) => this.recipes.set(list));
  }
}
