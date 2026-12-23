import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonInput, IonTitle, IonToolbar } from '@ionic/angular';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-forgot-password',
  imports: [ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mot de passe oublié</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (sent()) {
        <p role="status">
          Si un compte existe pour cette adresse, un lien de réinitialisation vient d'être envoyé.
          Ouvrez-le dans le navigateur de votre téléphone pour choisir un nouveau mot de passe.
        </p>
      } @else {
        <form [formGroup]="form" (ngSubmit)="submit()">
          <ion-input label="Adresse e-mail" labelPlacement="stacked" type="email" formControlName="email"></ion-input>
          <ion-button type="submit" expand="block" [disabled]="form.invalid || busy()">Envoyer le lien</ion-button>
        </form>
        @if (error()) {
          <p role="alert">{{ error() }}</p>
        }
      }
      <p><a routerLink="/connexion">Retour à la connexion</a></p>
    </ion-content>
  `,
})
export class ForgotPassword {
  private readonly auth = inject(AuthService);

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
  });
  protected readonly busy = signal(false);
  protected readonly sent = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.auth.forgotPassword(this.form.getRawValue().email).subscribe({
      next: () => this.sent.set(true),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
