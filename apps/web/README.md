# Application web (Angular 22)

Client Web du carnet de recettes. Il appelle l'API backend (`/api/v1`).

## Prérequis

- Node.js 22.12 ou plus récent (validé avec Node 22 LTS)
- npm

## Commandes

```bash
npm install
npm start        # serveur de développement sur http://localhost:4200, proxy /api vers le backend (8080)
npm test         # tests unitaires (Vitest)
npm run build    # build de production
```

Le backend doit tourner sur `http://localhost:8080` pour que la page d'accueil affiche la réponse de `/api/v1/ping`.
