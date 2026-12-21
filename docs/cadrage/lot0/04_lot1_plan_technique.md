# Lot 1 — Plan technique (à valider avant exécution)

Objectif : disposer d'un environnement exécutable et reproductible. Les trois composants (backend, Web, Android) démarrent, le backend communique avec PostgreSQL, les clients appellent une API de test, et la CI est verte.

Aucun fichier n'est créé tant que ce plan n'est pas validé.

## 1. Décisions appliquées

- Monorepo sans Nx (T5), structure du document 03.
- Maven (T3).
- Backend : Spring Boot, Spring Web, Spring Data JPA, Flyway, springdoc (OpenAPI), validation, erreurs RFC 7807.
- Clients : Angular (Web), Ionic Angular et Capacitor (Android uniquement).
- Docker Compose local : PostgreSQL, MinIO, Mailpit.
- Versions : Java LTS, Spring Boot stable, Angular, Ionic, Capacitor, Node LTS. Chaque version est vérifiée à la date de l'initialisation (étape 0 ci-dessous), car ces versions évoluent.

## 2. Étapes

### Étape 0 — Vérification des versions
- Relever les versions stables actuelles de Java, Spring Boot, Angular, Ionic, Capacitor, Node.js.
- Vérifier la compatibilité entre Angular, Ionic et Capacitor.
- Consigner les versions retenues dans `docs/decisions/ADR-001-versions.md`.
- Point de contrôle : je vous présente le tableau avant de passer à l'étape suivante.

### Étape 1 — Dépôt et documentation
- Créer l'arborescence du monorepo.
- Ajouter `README.md`, `.gitignore`, `.env.example`.
- Copier le dossier de cadrage et les livrables du lot 0 dans `docs/cadrage/`.
- Créer `docs/decisions/` avec les ADR de cette première itération (ADR-001 versions, ADR-002 monorepo sans Nx, ADR-003 Maven, ADR-004 authentification prévue, ADR-005 Android uniquement).

### Étape 2 — Backend Spring Boot
- Générer le projet Maven (`backend/`), avec les dépendances : Spring Web, Spring Data JPA, Validation, Flyway, PostgreSQL driver, springdoc, Actuator, tests (JUnit, Spring Boot Test, Testcontainers).
- Configurer les profils `local`, `test` et `prod`.
- Ajouter la gestion globale des erreurs au format RFC 7807.
- Ajouter une route `GET /api/v1/health` et une route de test `GET /api/v1/ping` (données statiques).
- Ajouter une migration Flyway vide `V1__init.sql` pour valider la chaîne de migration.
- Générer `contracts/openapi.yaml` depuis le backend.

### Étape 3 — Client Web Angular
- Initialiser `apps/web/` avec le CLI Angular, routage activé, style SCSS.
- Créer une structure de base : layout, page d'accueil, page 404, service HTTP vers `/api/v1/ping`.
- Configurer les environnements (local, prod) via les fichiers d'environnement, sans secret.
- Configurer le proxy de développement vers le backend.

### Étape 4 — Client Android Ionic + Capacitor
- Initialiser `apps/mobile/` avec Ionic Angular, Capacitor, cible Android uniquement (pas de plateforme iOS).
- Créer la navigation par onglets de base et une page de test appelant `/api/v1/ping`.
- Configurer l'URL du backend selon l'environnement (émulateur Android : adresse spéciale vers la machine hôte).
- Ajouter le projet Android généré par Capacitor.

### Étape 5 — Infrastructure locale
- `infrastructure/docker/docker-compose.yml` : PostgreSQL, MinIO, Mailpit, avec volumes nommés et healthchecks.
- Le backend se connecte à PostgreSQL et applique les migrations au démarrage.
- Aucun mot de passe réel dans le dépôt : valeurs de développement dans `.env.example`, copie locale dans `.env` ignorée par Git.

### Étape 6 — Intégration continue
- `.github/workflows/backend.yml` : build Maven, tests, Testcontainers.
- `.github/workflows/web.yml` : installation, lint, tests unitaires, build.
- `.github/workflows/mobile.yml` : installation, lint, tests unitaires, build web de l'application Ionic, synchronisation Capacitor (sans APK signé).
- Déclenchement sur pull request et sur `main`.

### Étape 7 — Vérification et bilan
- Démarrer la stack complète et vérifier les trois composants.
- Exécuter les tests et consigner les résultats réels.
- Mettre à jour le README avec les commandes de démarrage.

## 3. Tests et critères d'acceptation

| Critère | Vérification |
|---|---|
| Le backend démarre | `mvn spring-boot:run` avec la stack Docker, `GET /api/v1/health` renvoie 200 |
| Le backend communique avec PostgreSQL | Migration Flyway appliquée, table `flyway_schema_history` présente |
| Erreur normalisée | Requête invalide renvoie 400 au format `application/problem+json` |
| OpenAPI disponible | `contracts/openapi.yaml` généré et contient `/api/v1/ping` |
| Web appelle l'API | Page d'accueil affiche la réponse de `/api/v1/ping` |
| Android appelle l'API | Page de test affichée sur émulateur avec la réponse de `/api/v1/ping` |
| Tests backend | Tests unitaires et d'intégration Testcontainers exécutés |
| Tests Web | Tests unitaires Angular exécutés |
| Tests mobile | Tests unitaires exécutés |
| CI | Pipelines verts sur une pull request de test |
| Aucun secret | Recherche de secrets dans le dépôt sans résultat |

Les résultats réels des tests seront rapportés, sans déclaration préalable de réussite.

## 4. Risques identifiés

- Compatibilité entre les versions Angular, Ionic et Capacitor : vérifiée à l'étape 0, et une version précise est fixée dans l'ADR.
- Accès au backend depuis l'émulateur Android : adresse spécifique à configurer, à documenter.
- Temps de build Android en CI : limiter la CI mobile à la vérification du build web et de la synchronisation Capacitor, l'APK signé étant hors périmètre du lot 1.
- Environnement de l'émulateur Android nécessaire pour la vérification : à confirmer côté poste de développement.

## 5. Points à confirmer avant exécution

1. Validez-vous l'ordre des étapes et le périmètre ci-dessus ?
2. Pouvez-vous confirmer que la vérification de versions (étape 0) peut être faite au moment de l'exécution, avec présentation du tableau pour validation ?
3. Avez-vous un poste ou un environnement où je dois préparer les fichiers (ou souhaitez-vous que je les livre sous forme d'archive) ? Je ne peux pas lancer d'émulateur Android ni de déploiement depuis cet environnement, donc les vérifications sur émulateur et les tests réels de l'étape 7 devront être faits de votre côté, ou relevés par vous.
