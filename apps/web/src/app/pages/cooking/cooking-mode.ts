import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RecipeResponse } from '../../core/recipes/recipe.models';
import { RecipeService } from '../../core/recipes/recipe.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';
import { nextStep, previousStep, toggleChecked } from '../../core/cooking/cooking-steps';

/** Écran pensé pour le téléphone : une étape à la fois, ingrédients à cocher, écran maintenu allumé. */
interface ScreenLock {
  release(): Promise<void>;
}

@Component({
  selector: 'app-cooking-mode',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (recipe(); as r) {
      <header class="top">
        <a routerLink="/recettes" [attr.aria-label]="'Retour à la fiche de ' + r.name">← Fiche</a>
        <button type="button" class="secondary" (click)="toggleListView()" [attr.aria-pressed]="listView()">
          {{ listView() ? 'Vue pas à pas' : 'Vue liste' }}
        </button>
      </header>
      <h1>{{ r.name }}</h1>

      <details class="ingredients" open>
        <summary>Ingrédients ({{ checkedCount() }}/{{ r.ingredients.length }} prêts)</summary>
        <ul>
          @for (line of r.ingredients; track $index; let i = $index) {
            <li>
              <label>
                <input type="checkbox" [checked]="checked().has(i)" (change)="toggle(i)" />
                @if (line.quantity !== null) { {{ line.quantity }} }
                @if (line.unitName) { {{ line.unitName }} }
                {{ line.ingredientName }}
              </label>
            </li>
          }
        </ul>
      </details>

      @if (listView()) {
        <ol class="all-steps">
          @for (step of r.steps; track $index) { <li>{{ step }}</li> }
        </ol>
      } @else {
        <section class="step" aria-live="polite" [attr.aria-label]="'Étape ' + (current() + 1) + ' sur ' + r.steps.length">
          <p class="counter">Étape {{ current() + 1 }} / {{ r.steps.length }}</p>
          <p class="text">{{ r.steps[current()] }}</p>
        </section>
        <nav class="controls" aria-label="Navigation entre les étapes">
          <button type="button" class="secondary" (click)="go(-1)" [disabled]="current() === 0">← Précédente</button>
          <button type="button" (click)="go(1)" [disabled]="current() === r.steps.length - 1">Suivante →</button>
        </nav>
      }
      <p class="hint">{{ wakeMessage() }}</p>
    }
    @if (error()) { <p role="alert">{{ error() }}</p> }
  `,
  styles: `
    .top { display: flex; justify-content: space-between; align-items: center; margin-bottom: var(--space-4); }
    .ingredients { margin-bottom: var(--space-6); }
    .ingredients label { display: flex; gap: var(--space-2); align-items: center; font-weight: 400; margin: 0.3rem 0; }
    .ingredients input { width: auto; margin: 0; }
    .step { min-height: 14rem; padding: var(--space-6); border-radius: var(--radius-md); background: var(--color-surface); border: 1px solid var(--color-border); }
    .counter { color: var(--color-muted); font-weight: 600; }
    .text { font-size: clamp(1.25rem, 1rem + 1.2vw, 1.8rem); line-height: 1.5; }
    .controls { display: flex; justify-content: space-between; gap: var(--space-3); margin-top: var(--space-6); }
    .controls button { flex: 1; min-height: 3.25rem; font-size: 1.05rem; }
    .all-steps li { margin-bottom: var(--space-3); font-size: 1.1rem; }
    .hint { color: var(--color-muted); font-size: 0.9rem; margin-top: var(--space-6); }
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
  protected readonly wakeMessage = signal('');
  private lock: ScreenLock | null = null;

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id') ?? '';
    this.recipes.get(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (recipe) => this.recipe.set(recipe),
      error: (err) => this.error.set(messageForCode(apiErrorCode(err))),
    });
    void this.keepScreenOn();
    this.destroyRef.onDestroy(() => void this.releaseScreen());
  }

  protected go(direction: 1 | -1): void {
    const total = this.recipe()?.steps.length ?? 0;
    this.current.set(direction === 1 ? nextStep(this.current(), total) : previousStep(this.current(), total));
  }

  protected toggle(index: number): void {
    this.checked.set(toggleChecked(this.checked(), index));
  }

  protected toggleListView(): void {
    this.listView.update((value) => !value);
  }

  /** Écran maintenu allumé quand le navigateur le permet (Wake Lock). Sinon, on le signale. */
  private async keepScreenOn(): Promise<void> {
    const wake = (navigator as Navigator & { wakeLock?: { request(type: 'screen'): Promise<ScreenLock> } }).wakeLock;
    if (!wake) {
      this.wakeMessage.set("L'écran peut se mettre en veille : réglez la durée d'affichage de votre appareil.");
      return;
    }
    try {
      this.lock = await wake.request('screen');
      this.wakeMessage.set("L'écran reste allumé pendant le mode cuisine.");
    } catch {
      this.wakeMessage.set("L'écran peut se mettre en veille : réglez la durée d'affichage de votre appareil.");
    }
  }

  private async releaseScreen(): Promise<void> {
    await this.lock?.release();
    this.lock = null;
  }
}
