import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonInput, IonItem, IonLabel, IonList, IonSelect, IonSelectOption, IonTitle, IonToolbar } from '@ionic/angular';
import { SearchResponse } from '../../core/carnet/carnet.service';
import { CommunityService } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, Difficulty } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-community-search',
  imports: [ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonSelect, IonSelectOption, IonButton, IonList, IonItem, IonLabel],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Découvrir</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <form [formGroup]="form" (ngSubmit)="run(0)">
        <ion-input label="Nom (accents ignorés)" labelPlacement="stacked" formControlName="query"></ion-input>
        <ion-select label="Difficulté" labelPlacement="stacked" formControlName="difficulty">
          <ion-select-option [value]="null">Toutes</ion-select-option>
          @for (key of difficulties; track key) { <ion-select-option [value]="key">{{ labels[key] }}</ion-select-option> }
        </ion-select>
        <ion-button expand="block" type="submit">Rechercher</ion-button>
      </form>
      @if (error()) { <p role="alert">{{ error() }}</p> }
      @if (result(); as r) {
        <p role="status">{{ r.totalElements }} recette(s) publique(s)</p>
        <ion-list>
          @for (recipe of r.items; track recipe.id) {
            <ion-item [routerLink]="['/communaute/recettes', recipe.id]" detail="true">
              <ion-label><h2>{{ recipe.name }}</h2><p>{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</p></ion-label>
            </ion-item>
          }
        </ion-list>
        <ion-button fill="outline" [disabled]="r.page === 0" (click)="run(r.page - 1)">Précédent</ion-button>
        <ion-button fill="outline" [disabled]="r.page + 1 >= r.totalPages" (click)="run(r.page + 1)">Suivant</ion-button>
      }
      <p><a routerLink="/recettes">← Mes recettes</a></p>
    </ion-content>
  `,
})
export class CommunitySearch {
  private readonly community = inject(CommunityService);
  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly difficulties = Object.keys(DIFFICULTY_LABELS) as Difficulty[];
  protected readonly result = signal<SearchResponse | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly form = new FormGroup({
    query: new FormControl('', { nonNullable: true }),
    difficulty: new FormControl<Difficulty | null>(null),
  });

  constructor() {
    this.run(0);
  }

  protected run(page: number): void {
    const value = this.form.getRawValue();
    this.community.search({ query: value.query, difficulty: value.difficulty, sort: 'name', page }).subscribe({
      next: (response) => {
        this.error.set(null);
        this.result.set(response);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
