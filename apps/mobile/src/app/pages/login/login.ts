import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonInput, IonTitle, IonToolbar } from '@ionic/angular';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Connexion</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <form [formGroup]="form" (ngSubmit)="submit()">
        <ion-input label="Adresse e-mail" labelPlacement="stacked" type="email" formControlName="email"></ion-input>
        <ion-input label="Mot de passe" labelPlacement="stacked" type="password" formControlName="password"></ion-input>
        <ion-button type="submit" expand="block" [disabled]="form.invalid || busy()">Se connecter</ion-button>
      </form>
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      @if (pendingDeletion()) {
        <ion-button expand="block" fill="outline" (click)="restore()" [disabled]="busy()">Restaurer mon compte</ion-button>
      }
      <p><a routerLink="/mot-de-passe-oublie">Mot de passe oublié ?</a></p>
      <p>Pas encore de compte ? <a routerLink="/inscription">Créer un compte</a></p>
    </ion-content>
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly pendingDeletion = signal(false);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.pendingDeletion.set(false);
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigate(['/compte']),
      error: (err) => {
        this.busy.set(false);
        const code = apiErrorCode(err);
        this.error.set(messageForCode(code));
        this.pendingDeletion.set(code === 'ACCOUNT_PENDING_DELETION');
      },
    });
  }

  protected restore(): void {
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.auth.restoreAccount(email, password).subscribe({
      next: () => this.submit(),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
