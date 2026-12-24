import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CommunityService } from '../../core/community/community.service';
import { SearchResponse } from '../../core/carnet/carnet.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, Difficulty } from '../../core/recipes/recipe.models';

/** Recherche publique : accessible sans compte. */
@Component({
  selector: 'app-community-search',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Découvrir des recettes</h1>
    <form [formGroup]="form" (ngSubmit)="run(0)">
      <label>
        Nom de la recette (accents ignorés)
        <input formControlName="query" />
      </label>
      <label>
        Difficulté
        <select formControlName="difficulty">
          <option [ngValue]="null">Toutes</option>
          @for (key of difficulties; track key) { <option [ngValue]="key">{{ labels[key] }}</option> }
        </select>
      </label>
      <button type="submit">Rechercher</button>
    </form>
    @if (error()) { <p role="alert">{{ error() }}</p> }
    @if (result(); as r) {
      <p role="status">{{ r.totalElements }} recette(s) publique(s)</p>
      <ul class="results">
        @for (recipe of r.items; track recipe.id) {
          <li><a [routerLink]="['/communaute/recettes', recipe.id]">{{ recipe.name }}</a>
            <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span></li>
        }
      </ul>
      <nav class="pager">
        <button type="button" class="secondary" [disabled]="r.page === 0" (click)="run(r.page - 1)">← Précédent</button>
        <span>Page {{ r.page + 1 }} / {{ Math.max(r.totalPages, 1) }}</span>
        <button type="button" class="secondary" [disabled]="r.page + 1 >= r.totalPages" (click)="run(r.page + 1)">Suivant →</button>
      </nav>
    }
  `,
  styles: `
    .results { list-style: none; padding: 0; }
    .results li { padding: 0.6rem 0; border-bottom: 1px solid var(--color-border); }
    .meta { color: var(--color-muted); font-size: 0.9rem; }
    .pager { display: flex; justify-content: space-between; align-items: center; margin-top: 1rem; }
  `,
})
export class CommunitySearch {
  private readonly community = inject(CommunityService);
  protected readonly Math = Math;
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
