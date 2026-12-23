# Application mobile (Ionic 9 + Capacitor 8, Android)

Client Android du carnet de recettes. Cible Android uniquement (ADR-005).

## Prérequis

- Node.js 22.12 ou plus récent
- Android Studio, avec un SDK Android et un émulateur
- Le backend démarré sur le port 8080 (et PostgreSQL)

## Commandes

```bash
npm install
npm test                 # tests unitaires (Vitest)
npm run build            # build web de production
npx cap sync android     # copie le build web dans le projet Android
```

## Lancer sur l'émulateur

1. Démarrer PostgreSQL et le backend (voir `backend/README.md`).
2. Rediriger le port de l'émulateur vers la machine hôte (PowerShell, émulateur lancé) :

```powershell
adb reverse tcp:8080 tcp:8080
```

Cette redirection doit être relancée à chaque démarrage de l'émulateur. Vérifiez-la avec `adb reverse --list`.

3. Dans `apps/mobile` : `npx cap sync android`, après avoir reconstruit en développement avec `npx ng build --configuration development`.
4. Ouvrir le dossier `android/` dans Android Studio (projet copié sous Windows, voir ci-dessous) et lancer l'application sur l'émulateur.

L'application appelle `http://localhost:8080/api/v1/ping`. La carte « Adresse de l'API » doit afficher cette adresse, et « API disponible : pong » doit s'afficher.

Alternative : si le mode réseau `mirrored` est activé dans WSL (`.wslconfig`), l'émulateur atteint aussi le backend à `http://10.0.2.2:8080`, sans `adb reverse`. Dans ce cas, changer `nativeApiBaseUrl` dans `src/environments/environment.ts`.

**Projet Android sous Windows** : Gradle ne fonctionne pas correctement à travers `\\wsl$`. Copiez le dossier `apps/mobile` complet (avec `node_modules`) sous Windows, par exemple dans `C:\Users\<vous>\work\mobile`, puis ouvrez `android/` depuis cette copie. Après chaque `cap sync`, recopiez le dossier `android/app/src/main/assets`.

## Points à connaître

- `capacitor.config.ts` : `allowMixedContent` est activé pour le développement. Il doit être désactivé avant toute distribution, et l'API de production doit être en HTTPS.
- `android/app/src/debug/AndroidManifest.xml` autorise le HTTP en clair uniquement dans le build de débogage.
- L'URL de production (`src/environments/environment.prod.ts`) reste un placeholder : l'hébergement n'est pas encore défini (T7).
- Le backend autorise l'origine `https://localhost` (CORS), que l'application Android utilise (configuration `app.cors.allowed-origins`).

## Authentification

- L'access token reste en mémoire ; le refresh token est stocké dans le Keystore Android, via `@aparajita/capacitor-secure-storage`.
- Les appels `/api/v1/auth/*` ne reçoivent jamais l'access token. Sur 401, l'application renouvelle la session une seule fois avec le refresh token stocké.
- Le lien de réinitialisation du mot de passe s'ouvre dans le navigateur du téléphone : la page correspondante est disponible sur le Web.
- Après toute modification du code, reconstruire en développement pour l'émulateur : `npx ng build --configuration development`, puis `npx cap sync android`.
