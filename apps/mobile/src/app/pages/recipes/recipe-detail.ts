import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonSelect, IonSelectOption, IonTextarea, IonTitle, IonToolbar } from '@ionic/angular';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { DIFFICULTY_LABELS, RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';
import { CarnetService } from '../../core/carnet/carnet.service';
import { sharePdf } from '../../core/pdf/pdf-export';
import { CommunityService, Visibility } from '../../core/community/community.service';

@Component({
  selector: 'app-recipe-detail',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonButton, IonTextarea, IonSelect, IonSelectOption],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Recette</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (recipe(); as r) {
        <h1>{{ r.name }}</h1>
        @if (photoUrl()) {
          <img class="photo" [src]="photoUrl()" [alt]="'Photo : ' + r.name" />
        }
        <p class="meta">{{ labels[r.difficulty] }} · {{ r.servings }} pers.</p>
        @if (r.description) { <p>{{ r.description }}</p> }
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
        <h2>Étapes</h2>
        <ol>
          @for (step of r.steps; track $index) { <li>{{ step }}</li> }
        </ol>
        <h2>Visibilité</h2>
        <ion-select label="Qui peut voir cette recette ?" labelPlacement="stacked" [value]="visibility()"
                    (ionChange)="visibility.set($event.detail.value)">
          <ion-select-option value="PRIVATE">Privée (moi seulement)</ion-select-option>
          <ion-select-option value="UNLISTED">Non répertoriée (membres vérifiés avec le lien)</ion-select-option>
          <ion-select-option value="PUBLIC">Publique (visible dans la communauté)</ion-select-option>
        </ion-select>
        <ion-button expand="block" fill="outline" (click)="saveVisibility()" [disabled]="visibility() === r.visibility">Enregistrer la visibilité</ion-button>
        @if (visibilityMessage()) { <p role="status">{{ visibilityMessage() }}</p> }
        <ion-button expand="block" [routerLink]="['/recettes', r.id, 'cuisine']">Mode cuisine</ion-button>
        <ion-button expand="block" fill="outline" (click)="exportPdf()">Exporter en PDF</ion-button>
        <ion-button expand="block" [routerLink]="['/recettes', r.id, 'modifier']">Modifier</ion-button>
        <ion-button expand="block" fill="outline" (click)="togglePreferred()">
          {{ preferred() ? '★ Retirer des préférées' : '☆ Marquer comme préférée' }}
        </ion-button>
        <ion-button expand="block" fill="outline" (click)="remove()">Supprimer</ion-button>
        <h2>Ma note</h2>
        <ion-textarea label="Note personnelle" labelPlacement="stacked" [value]="noteDraft()"
                      (ionInput)="noteDraft.set($any($event).detail.value ?? '')" [autoGrow]="true"></ion-textarea>
        <ion-button expand="block" (click)="saveNote()" [disabled]="noteBusy()">Enregistrer la note</ion-button>
        <ion-button expand="block" fill="clear" color="danger" (click)="deleteNote()" [disabled]="!noteSaved()">Supprimer la note</ion-button>
        @if (noteMessage()) { <p role="status">{{ noteMessage() }}</p> }
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      <p><a routerLink="/mes-recettes">← Mes recettes</a></p>
    </ion-content>
  `,
  styles: `
    .photo { display: block; width: 100%; max-height: 16rem; object-fit: cover; border-radius: 14px; margin-bottom: 1rem; }
    .meta { color: var(--ion-color-step-500); }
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
      this.noteMessage.set("Écrivez une note avant de l'enregistrer.");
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

  private loadPhoto(): void {
    this.recipes.photo(this.id, 'full').pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (blob) => {
        this.revokePhoto();
        this.photoUrl.set(URL.createObjectURL(blob));
      },
      error: () => this.photoUrl.set(null),
    });
  }

  protected saveVisibility(): void {
    this.community.setVisibility(this.id, this.visibility() as Visibility).subscribe({
      next: () => {
        this.visibilityMessage.set('Visibilité enregistrée.');
        this.recipe.update((r) => (r ? { ...r, visibility: this.visibility() } : r));
      },
      error: (err) => this.visibilityMessage.set(messageForCode(apiErrorCode(err))),
    });
  }

  protected exportPdf(): void {
    const name = (this.recipe()?.name ?? 'recette').replace(/[^\p{L}\p{N} _-]/gu, '').trim() || 'recette';
    this.recipes.pdf(this.id).subscribe({
      next: (blob) => void sharePdf(blob, `${name}.pdf`).catch(() => this.error.set("Le PDF n'a pas pu être partagé.")),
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
