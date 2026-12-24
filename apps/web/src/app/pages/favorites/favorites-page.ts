import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommunityService } from '../../core/community/community.service';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-favorites-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mes favoris</h1>
    @if (recipes().length === 0) {
      <p>Aucun favori. Trouvez des recettes dans <a routerLink="/communaute">Découvrir</a>.</p>
    }
    <ul class="results">
      @for (recipe of recipes(); track recipe.id) {
        <li><a [routerLink]="['/communaute/recettes', recipe.id]">{{ recipe.name }}</a>
          <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span></li>
      }
    </ul>
  `,
  styles: `
    .meta { color: var(--color-muted); }
    .results { list-style: none; padding: 0; }
    .results li { padding: 0.6rem 0; border-bottom: 1px solid var(--color-border); }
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
