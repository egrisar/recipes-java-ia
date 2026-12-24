import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { KeepAwake } from '@capacitor-community/keep-awake';
import { IonButton, IonCheckbox, IonContent, IonHeader, IonTitle, IonToolbar } from '@ionic/angular';
import { nextStep, previousStep, toggleChecked } from '../../core/cooking/cooking-steps';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';

/**
 * Mode cuisine sur Android : une étape à la fois, ingrédients à cocher (état local, jamais enregistré),
 * écran maintenu allumé pendant toute la session.
 */
@Component({
  selector: 'app-cooking-mode',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonButton, IonCheckbox],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mode cuisine</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (recipe(); as r) {
        <h1>{{ r.name }}</h1>
        <ion-button expand="block" fill="outline" (click)="listView.set(!listView())" [attr.aria-pressed]="listView()">
          {{ listView() ? 'Vue pas à pas' : 'Vue liste' }}
        </ion-button>

        <details open>
          <summary>Ingrédients ({{ checkedCount() }}/{{ r.ingredients.length }} prêts)</summary>
          @for (line of r.ingredients; track $index; let i = $index) {
            <ion-checkbox [checked]="checked().has(i)" (ionChange)="toggle(i)" labelPlacement="end">
              @if (line.quantity !== null) { {{ line.quantity }} }
              @if (line.unitName) { {{ line.unitName }} }
              {{ line.ingredientName }}
            </ion-checkbox>
          }
        </details>

        @if (listView()) {
          <ol>
            @for (step of r.steps; track $index) { <li>{{ step }}</li> }
          </ol>
        } @else {
          <section class="step" aria-live="polite">
            <p class="counter">Étape {{ current() + 1 }} / {{ r.steps.length }}</p>
            <p class="text">{{ r.steps[current()] }}</p>
          </section>
          <div class="controls">
            <ion-button fill="outline" (click)="go(-1)" [disabled]="current() === 0">← Précédente</ion-button>
            <ion-button (click)="go(1)" [disabled]="current() === r.steps.length - 1">Suivante →</ion-button>
          </div>
        }
        <p class="hint">{{ keepAwakeMessage() }}</p>
      }
      @if (error()) { <p role="alert">{{ error() }}</p> }
      <p><a [routerLink]="['/recettes', recipe()?.id]">← Fiche</a></p>
    </ion-content>
  `,
  styles: `
    .step { min-height: 12rem; padding: 1rem; border-radius: 14px; background: var(--ion-card-background); border: 1px solid var(--ion-border-color); }
    .counter { color: var(--ion-color-step-500); font-weight: 600; }
    .text { font-size: 1.3rem; line-height: 1.5; }
    .controls { display: grid; grid-template-columns: 1fr 1fr; gap: 0.5rem; margin-top: 1rem; }
    .hint { color: var(--ion-color-step-500); font-size: 0.9rem; }
  `,
})
export class CookingMode implements OnInit {
  private readonly recipes = inject(RecipeService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly recipe = signal<RecipeResponse | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly current = signal(0);
  protected readonly listView = signal(false);
  protected readonly checked = signal<Set<number>>(new Set());
  protected readonly checkedCount = computed(() => this.checked().size);
  protected readonly keepAwakeMessage = signal('');

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') ?? '';
    this.recipes.get(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (recipe) => this.recipe.set(recipe),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    void this.keepScreenOn();
    this.destroyRef.onDestroy(() => void KeepAwake.allowSleep());
  }

  protected go(direction: 1 | -1): void {
    const total = this.recipe()?.steps.length ?? 0;
    this.current.set(direction === 1 ? nextStep(this.current(), total) : previousStep(this.current(), total));
  }

  protected toggle(index: number): void {
    this.checked.set(toggleChecked(this.checked(), index));
  }

  private async keepScreenOn(): Promise<void> {
    try {
      const support = await KeepAwake.isSupported();
      if (!support.isSupported) {
        this.keepAwakeMessage.set("L'écran peut se mettre en veille : réglez la durée d'affichage du téléphone.");
        return;
      }
      await KeepAwake.keepAwake();
      this.keepAwakeMessage.set("L'écran reste allumé pendant le mode cuisine.");
    } catch {
      this.keepAwakeMessage.set("L'écran peut se mettre en veille : réglez la durée d'affichage du téléphone.");
    }
  }
}
