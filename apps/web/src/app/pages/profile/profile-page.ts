import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CommunityService, ProfilePublic } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeSummary } from '../../core/recipes/recipe.models';

@Component({
  selector: 'app-profile-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (profile(); as p) {
      <h1>{{ p.pseudo }}</h1>
      @if (p.countryName) { <p class="meta">{{ p.countryName }}</p> }
      @if (p.biography) { <p>{{ p.biography }}</p> }
      <h2>Recettes publiques</h2>
      @if (recipes().length === 0) {
        <p>Aucune recette publique pour le moment.</p>
      }
      <ul class="results">
        @for (recipe of recipes(); track recipe.id) {
          <li><a [routerLink]="['/communaute/recettes', recipe.id]">{{ recipe.name }}</a>
            <span class="meta">{{ labels[recipe.difficulty] }} · {{ recipe.servings }} pers.</span></li>
        }
      </ul>
    }
    @if (error()) { <p role="alert">{{ error() }}</p> }
    <p><a routerLink="/communaute">← Découvrir</a></p>
  `,
  styles: `
    .meta { color: var(--color-muted); }
    .results { list-style: none; padding: 0; }
    .results li { padding: 0.6rem 0; border-bottom: 1px solid var(--color-border); }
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
