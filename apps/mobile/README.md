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

1. Démarrer le backend et PostgreSQL (voir `backend/README.md` et `infrastructure/docker`).
2. Dans `apps/mobile` : `npx cap sync android`.
3. Ouvrir le dossier `android/` dans Android Studio et lancer l'application sur l'émulateur.

L'émulateur atteint la machine hôte à l'adresse `10.0.2.2`. L'application appelle donc `http://10.0.2.2:8080/api/v1/ping`.

## Points à connaître

- `capacitor.config.ts` : `allowMixedContent` est activé pour le développement. Il doit être désactivé avant toute distribution, et l'API de production doit être en HTTPS.
- `android/app/src/debug/AndroidManifest.xml` autorise le HTTP en clair uniquement dans le build de débogage.
- L'URL de production (`src/environments/environment.prod.ts`) reste un placeholder : l'hébergement n'est pas encore défini (T7).
- Le backend doit autoriser l'origine `https://localhost` (CORS), que l'application Android utilise. Cette configuration fait l'objet d'une modification distincte du backend.
