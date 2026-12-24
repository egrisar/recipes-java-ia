import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Comment, CommunityService, ReportReason } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';

/** Recette publique : lisible sans compte. Commenter, signaler et mettre en favori exigent un compte vérifié. */
@Component({
  selector: 'app-community-recipe',
  imports: [ReactiveFormsModule, RouterLink, DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (recipe(); as r) {
      <h1>{{ r.name }}</h1>
      <p class="meta">{{ labels[r.difficulty] }} · {{ r.servings }} pers.</p>
      @if (auth.isAuthenticated()) {
        <button type="button" class="secondary" (click)="toggleFavorite()">
          {{ favorite() ? '★ Retirer des favoris' : '☆ Ajouter aux favoris' }}
        </button>
      }
      <h2>Ingrédients</h2>
      <ul>
        @for (line of r.ingredients; track $index) {
          <li>@if (line.quantity !== null) { {{ line.quantity }} } @if (line.unitName) { {{ line.unitName }} } {{ line.ingredientName }}</li>
        }
      </ul>
      <h2>Étapes</h2>
      <ol>
        @for (step of r.steps; track $index) { <li>{{ step }}</li> }
      </ol>
    }

    <section class="comments" aria-labelledby="comments-title">
      <h2 id="comments-title">Commentaires</h2>
      @if (comments().length === 0) {
        <p>Aucun commentaire pour le moment.</p>
      }
      <ul>
        @for (c of comments(); track c.id) {
          <li>
            <strong>{{ c.authorName }}</strong> <span class="meta">{{ c.createdAt | date: 'dd/MM/yyyy' }}</span>
            <p>{{ c.content }}</p>
            @if (auth.isAuthenticated()) {
              <button type="button" class="secondary" (click)="report(c)">Signaler</button>
            }
          </li>
        }
      </ul>
      @if (auth.isAuthenticated()) {
        <form (ngSubmit)="send()">
          <label>
            Votre commentaire
            <textarea [formControl]="draft" rows="3" maxlength="2000"></textarea>
          </label>
          <button type="submit" [disabled]="!draft.value.trim() || busy()">Publier</button>
        </form>
      } @else {
        <p><a routerLink="/connexion">Connectez-vous</a> pour commenter ou mettre en favori.</p>
      }
    </section>

    @if (message()) { <p role="status">{{ message() }}</p> }
    @if (error()) { <p role="alert">{{ error() }}</p> }
    <p><a routerLink="/communaute">← Découvrir</a></p>
  `,
  styles: `
    .meta { color: var(--color-muted); }
    .comments { margin-top: 2rem; }
    .comments li { padding: 0.8rem 0; border-bottom: 1px solid var(--color-border); }
  `,
})
export class CommunityRecipe implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly community = inject(CommunityService);
  private readonly route = inject(ActivatedRoute);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipe = signal<RecipeResponse | null>(null);
  protected readonly comments = signal<Comment[]>([]);
  protected readonly favorite = signal(false);
  protected readonly busy = signal(false);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly draft = new FormControl('', { nonNullable: true });
  private id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id') ?? '';
    this.community.readPublic(this.id).subscribe({
      next: (recipe) => this.recipe.set(recipe),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    this.community.comments(this.id).subscribe((list) => this.comments.set(list));
    if (this.auth.isAuthenticated()) {
      this.community.myFavorites().subscribe((list) => this.favorite.set(list.some((r) => r.id === this.id)));
    }
  }

  protected toggleFavorite(): void {
    const request = this.favorite() ? this.community.removeFavorite(this.id) : this.community.addFavorite(this.id);
    request.subscribe({
      next: () => this.favorite.set(!this.favorite()),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected send(): void {
    const content = this.draft.value.trim();
    if (!content) return;
    this.busy.set(true);
    this.community.addComment(this.id, content).subscribe({
      next: (created) => {
        this.comments.update((list) => [...list, created]);
        this.draft.setValue('');
        this.busy.set(false);
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }

  /** Signalement : motif SPAM par défaut ; une seule fois par membre. */
  protected report(comment: Comment): void {
    const reason: ReportReason = 'SPAM';
    this.community.reportComment(comment.id, reason).subscribe({
      next: () => this.message.set('Merci, ce commentaire a été signalé.'),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
