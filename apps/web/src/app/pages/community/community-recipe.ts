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
          <li [class.hidden-comment]="c.hidden">
            <strong>{{ c.authorName }}</strong> <span class="meta">{{ c.createdAt | date: 'dd/MM/yyyy' }}</span>
            @if (c.hidden) { <span class="meta">(masqué)</span> }
            @if (editing() === c.id) {
              <textarea [value]="editDraft()" (input)="editDraft.set($any($event.target).value)" rows="3" maxlength="2000"
                        aria-label="Modifier mon commentaire"></textarea>
              <button type="button" (click)="saveEdit(c)" [disabled]="!editDraft().trim()">Enregistrer</button>
              <button type="button" class="secondary" (click)="editing.set(null)">Annuler</button>
            } @else {
              <p>{{ c.content }}</p>
            }
            <div class="actions">
              @if (c.mine) {
                <button type="button" class="secondary" (click)="startEdit(c)">Modifier</button>
                <button type="button" class="secondary" (click)="remove(c)">Supprimer</button>
              }
              @if (c.hideable) {
                <button type="button" class="secondary" (click)="toggleHidden(c)">{{ c.hidden ? 'Réafficher' : 'Masquer' }}</button>
              }
              @if (auth.isAuthenticated() && !c.mine) {
                <button type="button" class="secondary" (click)="report(c)">Signaler</button>
              }
            </div>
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
    .hidden-comment { opacity: 0.6; }
    .actions { display: flex; flex-wrap: wrap; gap: 0.4rem; }
    .actions button { margin-bottom: 0; }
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
  protected readonly editing = signal<string | null>(null);
  protected readonly editDraft = signal('');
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

  protected startEdit(comment: Comment): void {
    this.editing.set(comment.id);
    this.editDraft.set(comment.content);
  }

  protected saveEdit(comment: Comment): void {
    this.community.editComment(comment.id, this.editDraft().trim()).subscribe({
      next: (updated) => {
        this.comments.update((list) => list.map((c) => (c.id === updated.id ? { ...c, ...updated } : c)));
        this.editing.set(null);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected remove(comment: Comment): void {
    if (!window.confirm('Supprimer votre commentaire ?')) return;
    this.community.deleteComment(comment.id).subscribe({
      next: () => this.comments.update((list) => list.filter((c) => c.id !== comment.id)),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  /** Masquer ou réafficher : le commentaire reste visible au propriétaire, marqué « masqué ». */
  protected toggleHidden(comment: Comment): void {
    const hidden = !comment.hidden;
    this.community.setCommentHidden(comment.id, hidden).subscribe({
      next: () => this.comments.update((list) => list.map((c) => (c.id === comment.id ? { ...c, hidden } : c))),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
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
