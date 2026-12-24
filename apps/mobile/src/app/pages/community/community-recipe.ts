import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonTitle, IonToolbar } from '@ionic/angular';
import { AuthService } from '../../core/auth/auth.service';
import { Comment, CommunityService } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';

/** Recette publique sur Android : lecture libre, commentaires, favoris pour les membres vérifiés. */
@Component({
  selector: 'app-community-recipe',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, IonHeader, IonToolbar, IonTitle, IonContent, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Recette publique</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (recipe(); as r) {
        <h1>{{ r.name }}</h1>
        <p>{{ labels[r.difficulty] }} · {{ r.servings }} pers.</p>
        @if (auth.isAuthenticated()) {
          <ion-button expand="block" fill="outline" (click)="toggleFavorite()">
            {{ favorite() ? '★ Retirer des favoris' : '☆ Ajouter aux favoris' }}
          </ion-button>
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

      <h2>Commentaires</h2>
      @if (comments().length === 0) { <p>Aucun commentaire pour le moment.</p> }
      @for (c of comments(); track c.id) {
        <div class="comment" [class.hidden-comment]="c.hidden">
          <strong>{{ c.authorName }}</strong> <span class="meta">{{ c.createdAt | date: 'dd/MM/yyyy' }}</span>
          @if (c.hidden) { <span class="meta">(masqué)</span> }
          @if (editing() === c.id) {
            <textarea [value]="editDraft()" (input)="editDraft.set($any($event.target).value)" rows="3" maxlength="2000" aria-label="Modifier mon commentaire"></textarea>
            <ion-button size="small" (click)="saveEdit(c)" [disabled]="!editDraft().trim()">Enregistrer</ion-button>
            <ion-button size="small" fill="outline" (click)="editing.set(null)">Annuler</ion-button>
          } @else {
            <p>{{ c.content }}</p>
          }
          <div class="actions">
            @if (c.mine) {
              <ion-button size="small" fill="outline" (click)="startEdit(c)">Modifier</ion-button>
              <ion-button size="small" fill="outline" color="danger" (click)="remove(c)">Supprimer</ion-button>
            }
            @if (c.hideable) {
              <ion-button size="small" fill="outline" (click)="toggleHidden(c)">{{ c.hidden ? 'Réafficher' : 'Masquer' }}</ion-button>
            }
            @if (auth.isAuthenticated() && !c.mine) {
              <ion-button size="small" fill="outline" (click)="report(c)">Signaler</ion-button>
            }
          </div>
        </div>
      }

      @if (auth.isAuthenticated()) {
        <textarea [formControl]="draft" rows="3" maxlength="2000" aria-label="Votre commentaire" placeholder="Votre commentaire"></textarea>
        <ion-button expand="block" (click)="send()" [disabled]="!draft.value.trim() || busy()">Publier</ion-button>
      } @else {
        <p><a routerLink="/connexion">Connectez-vous</a> pour commenter ou mettre en favori.</p>
      }

      @if (message()) { <p role="status">{{ message() }}</p> }
      @if (error()) { <p role="alert">{{ error() }}</p> }
      <p><a routerLink="/communaute">← Découvrir</a></p>
    </ion-content>
  `,
  styles: `
    .meta { color: var(--ion-color-step-500); }
    .comment { padding: 0.6rem 0; border-bottom: 1px solid var(--ion-border-color); }
    .hidden-comment { opacity: 0.6; }
    .actions { display: flex; flex-wrap: wrap; gap: 0.25rem; }
    textarea { width: 100%; margin: 0.5rem 0; }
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
  protected readonly editing = signal<string | null>(null);
  protected readonly editDraft = signal('');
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

  protected toggleHidden(comment: Comment): void {
    const hidden = !comment.hidden;
    this.community.setCommentHidden(comment.id, hidden).subscribe({
      next: () => this.comments.update((list) => list.map((c) => (c.id === comment.id ? { ...c, hidden } : c))),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected report(comment: Comment): void {
    this.community.reportComment(comment.id, 'SPAM').subscribe({
      next: () => this.message.set('Merci, ce commentaire a été signalé.'),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }
}
