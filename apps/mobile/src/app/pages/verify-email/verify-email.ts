import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonInput, IonTitle, IonToolbar } from '@ionic/angular';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-verify-email',
  imports: [ReactiveFormsModule, RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonInput, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Vérifier mon e-mail</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <p>Saisissez le code à 6 chiffres reçu à <strong>{{ email }}</strong>.</p>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <ion-input label="Code" labelPlacement="stacked" inputmode="numeric" maxlength="6" formControlName="code"></ion-input>
        <ion-button type="submit" expand="block" [disabled]="form.invalid || busy()">Vérifier</ion-button>
      </form>
      <ion-button expand="block" fill="outline" (click)="resend()" [disabled]="busy()">Renvoyer le code</ion-button>
      @if (message()) {
        <p role="status">{{ message() }}</p>
      }
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
      <p><a routerLink="/connexion">Retour à la connexion</a></p>
    </ion-content>
  `,
})
export class VerifyEmail {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly email = this.route.snapshot.queryParamMap.get('email') ?? '';
  protected readonly form = new FormGroup({
    code: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/^\d{6}$/)] }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.auth.verifyEmail(this.email, this.form.getRawValue().code).subscribe({
      next: () => this.router.navigate(['/connexion']),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }

  protected resend(): void {
    this.busy.set(true);
    this.error.set(null);
    this.auth.resendVerification(this.email).subscribe({
      next: () => {
        this.busy.set(false);
        this.message.set("Si ce compte existe et n'est pas encore vérifié, un nouveau code a été envoyé.");
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
