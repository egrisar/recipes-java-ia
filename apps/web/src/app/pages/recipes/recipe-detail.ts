import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';
import { CarnetService } from '../../core/carnet/carnet.service';
import { CommunityService, Visibility } from '../../core/community/community.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-recipe-detail',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (recipe(); as r) {
      <h1>{{ r.name }}</h1>
      @if (photoUrl()) {
        <img class="photo" [src]="photoUrl()" [alt]="'Photo : ' + r.name" />
      }
      <p class="meta">
        {{ labels[r.difficulty] }} · {{ r.servings }} pers.
        @if (r.preparationMinutes !== null) { · préparation {{ r.preparationMinutes }} min }
        @if (r.cookingMinutes !== null) { · cuisson {{ r.cookingMinutes }} min }
      </p>
      @if (r.description) {
        <p>{{ r.description }}</p>
      }
      <div class="sections">
      <div>
      <h2>Ingrédients</h2>
      <ul>
        @for (line of r.ingredients; track $index) {
          <li>
            @if (line.quantity !== null) { {{ line.quantity }} }
            @if (line.unitName) { {{ line.unitName }} }
            {{ line.ingredientName }}
            @if (line.note) { <em>({{ line.note }})</em> }
          </li>
        }
      </ul>
      </div>
      <div>
      <h2>Étapes</h2>
      <ol class="steps">
        @for (step of r.steps; track $index) {
          <li>{{ step }}</li>
        }
      </ol>
      </div>
      </div>
      <section class="visibility" aria-labelledby="visibility-title">
        <h2 id="visibility-title">Visibilité</h2>
        <label>
          Qui peut voir cette recette ?
          <select [value]="visibility()" (change)="visibility.set($any($event.target).value)">
            <option value="PRIVATE">Privée (moi seulement)</option>
            <option value="UNLISTED">Non répertoriée (membres vérifiés avec le lien)</option>
            <option value="PUBLIC">Publique (visible dans la communauté)</option>
          </select>
        </label>
        <button type="button" class="secondary" (click)="saveVisibility()" [disabled]="visibility() === r.visibility">
          Enregistrer la visibilité
        </button>
        @if (visibilityMessage()) { <p role="status">{{ visibilityMessage() }}</p> }
      </section>
      <div class="actions">
        <a class="button-link" [routerLink]="['/recettes', r.id, 'cuisine']">Mode cuisine</a>
        <button type="button" class="secondary" (click)="downloadPdf()">Télécharger en PDF</button>
        <a [routerLink]="['/recettes', r.id, 'modifier']">Modifier</a>
        <button type="button" class="secondary" (click)="togglePreferred()">
          {{ preferred() ? '★ Retirer des préférées' : '☆ Marquer comme préférée' }}
        </button>
        <button type="button" class="secondary" (click)="remove()">Supprimer</button>
      </div>
      <section class="note">
        <h2>Ma note</h2>
        <textarea [value]="noteDraft()" (input)="noteDraft.set($any($event.target).value)" rows="3" maxlength="5000"
                  aria-label="Ma note personnelle"></textarea>
        <div class="actions">
          <button type="button" (click)="saveNote()" [disabled]="noteBusy()">Enregistrer la note</button>
          <button type="button" class="secondary" (click)="deleteNote()" [disabled]="!noteSaved()">Supprimer la note</button>
        </div>
        @if (noteMessage()) { <p role="status">{{ noteMessage() }}</p> }
      </section>
    }
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
  `,
  styles: `
    .photo {
      display: block;
      width: 100%;
      max-height: 22rem;
      object-fit: cover;
      border-radius: var(--radius-md);
      margin-bottom: var(--space-4);
    }
    .meta {
      color: var(--color-muted);
    }
    .steps li {
      margin-bottom: var(--space-3);
    }
    .sections {
      display: grid;
      gap: var(--space-6);
    }
    @media (min-width: 48rem) {
      .sections {
        grid-template-columns: 1fr 1.6fr;
      }
    }
    .button-link {
      display: inline-flex;
      align-items: center;
      padding: 0.75rem 1.4rem;
      border-radius: 999px;
      background: var(--color-accent-strong);
      color: var(--color-paper);
      border-bottom: none;
      font-weight: 600;
    }
    .actions {
      display: flex;
      align-items: center;
      gap: var(--space-4);
      margin-top: var(--space-6);
    }
  `,
})
export class RecipeDetail implements OnInit {
  private readonly recipes = inject(RecipeService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly carnet = inject(CarnetService);
  private readonly community = inject(CommunityService);

  protected readonly labels = DIFFICULTY_LABELS;
  protected readonly recipe = signal<RecipeResponse | null>(null);
  protected readonly photoUrl = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly preferred = signal(false);
  protected readonly visibility = signal('PRIVATE');
  protected readonly visibilityMessage = signal<string | null>(null);
  protected readonly noteDraft = signal('');
  protected readonly noteSaved = signal(false);
  protected readonly noteBusy = signal(false);
  protected readonly noteMessage = signal<string | null>(null);
  private id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('id') ?? '';
    this.recipes.get(this.id).subscribe({
      next: (recipe) => {
        this.recipe.set(recipe);
        this.visibility.set(recipe.visibility);
        this.loadPhoto();
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    this.destroyRef.onDestroy(() => this.revokePhoto());
    this.carnet.preferred().subscribe((list) => this.preferred.set(list.some((r) => r.id === this.id)));
    this.carnet.note(this.id).subscribe({
      next: (note) => {
        this.noteDraft.set(note.content);
        this.noteSaved.set(true);
      },
      error: () => this.noteSaved.set(false),
    });
  }

  protected togglePreferred(): void {
    const next = !this.preferred();
    this.carnet.setPreferred(this.id, next).subscribe({
      next: () => this.preferred.set(next),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected saveNote(): void {
    const content = this.noteDraft().trim();
    if (!content) {
      this.noteMessage.set('Écrivez une note avant de l\'enregistrer.');
      return;
    }
    this.noteBusy.set(true);
    this.carnet.saveNote(this.id, content).subscribe({
      next: () => {
        this.noteBusy.set(false);
        this.noteSaved.set(true);
        this.noteMessage.set('Note enregistrée.');
      },
      error: (err) => {
        this.noteBusy.set(false);
        this.noteMessage.set(messageForCode(apiErrorCode(err)));
      },
    });
  }

  protected deleteNote(): void {
    this.carnet.deleteNote(this.id).subscribe({
      next: () => {
        this.noteDraft.set('');
        this.noteSaved.set(false);
        this.noteMessage.set('Note supprimée.');
      },
      error: (err) => this.noteMessage.set(messageForCode(apiErrorCode(err))),
    });
  }

  /** Une recette sans photo répond 404 : on n'affiche simplement rien. */
  private loadPhoto(): void {
    this.recipes.photo(this.id, 'full').pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (blob) => {
        this.revokePhoto();
        this.photoUrl.set(URL.createObjectURL(blob));
      },
      error: () => this.photoUrl.set(null),
    });
  }

  /** Téléchargement du PDF : le blob devient un lien temporaire, révoqué aussitôt après. */
  protected saveVisibility(): void {
    this.community.setVisibility(this.id, this.visibility() as Visibility).subscribe({
      next: () => {
        this.visibilityMessage.set('Visibilité enregistrée.');
        this.recipe.update((r) => (r ? { ...r, visibility: this.visibility() } : r));
      },
      error: (err) => this.visibilityMessage.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected downloadPdf(): void {
    this.recipes.pdf(this.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `${this.recipe()?.name ?? 'recette'}.pdf`;
        link.click();
        URL.revokeObjectURL(url);
      },
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected remove(): void {
    if (!window.confirm('Supprimer cette recette ? Cette action est définitive.')) {
      return;
    }
    this.recipes.remove(this.id).subscribe({
      next: () => this.router.navigate(['/mes-recettes']),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
  }

  private revokePhoto(): void {
    const url = this.photoUrl();
    if (url) {
      URL.revokeObjectURL(url);
    }
  }
}
