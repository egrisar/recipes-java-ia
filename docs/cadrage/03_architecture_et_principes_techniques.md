# 3. Architecture cible et principes techniques

## 3.1 Stack retenue

- Base de données : PostgreSQL.
- Backend : Java / Spring Boot.
- Frontend Web : Angular.
- Application Android : Ionic Angular + Capacitor.
- API : REST / JSON.
- Contrat API : OpenAPI recommandé.
- Dépôt : GitHub.

Les interfaces Web et Android sont distinctes, mais partagent le même backend, les mêmes règles métier et les mêmes données.

## 3.2 Architecture logique

```text
Application Web Angular ─────┐
                             ├── API REST Spring Boot ─── PostgreSQL
Application Android Ionic ───┘
          │
          └── Stockage local en lecture seule pour le mode hors connexion
```

Principes :
- Le backend est la source de vérité.
- Les règles d'autorisation sont contrôlées côté backend.
- Le frontend ne doit jamais être considéré comme une barrière de sécurité.
- Les deux clients consomment les mêmes API.
- Les données locales Android sont un cache de consultation, pas une base de modifications hors ligne.

## 3.3 Organisation du dépôt

Structure indicative à valider au lot 0 :

```text
/
├── apps/
│   ├── web/                 # Angular
│   └── mobile/              # Ionic Angular + Capacitor
├── backend/
│   └── spring-boot/
├── docs/
│   ├── cadrage/
│   ├── architecture/
│   └── decisions/
├── infrastructure/
│   ├── docker/
│   └── deployment/
├── .github/
│   └── workflows/
├── .claude/
│   └── skills/
└── README.md
```

Un monorepo est envisagé. Nx peut être évalué pour la gestion des applications Angular, mais n'est pas encore une décision obligatoire. La structure exacte doit tenir compte des contraintes de l'outillage Ionic et Java.

## 3.4 Principes backend recommandés

- Spring Boot.
- Spring Web pour les API REST.
- Spring Data JPA pour l'accès aux données.
- Spring Security pour l'authentification et les autorisations.
- Flyway pour les migrations SQL.
- Validation des entrées côté serveur.
- Gestion centralisée des erreurs.
- Journalisation structurée.
- OpenAPI pour documenter les endpoints.

JWT et refresh tokens ont été envisagés mais ne sont pas encore validés comme choix définitif. Claude Code doit comparer les options adaptées aux clients Web et Android et proposer une solution sécurisée avant implémentation.

## 3.5 Principes base de données

- PostgreSQL comme base relationnelle.
- Clés primaires stables.
- Contraintes d'intégrité et index adaptés aux recherches.
- Dates stockées de manière cohérente (UTC recommandé).
- Migrations versionnées avec Flyway.
- Référentiels désactivables plutôt que supprimés lorsqu'ils sont utilisés.
- Prévoir l'indexation de la recherche par nom, catégorie et ingrédients.
- Définir les règles de suppression et d'anonymisation avant mise en production.

## 3.6 Gestion des fichiers et images

- Stockage des photos de recettes et de profils hors des colonnes binaires PostgreSQL, sauf justification contraire.
- Le backend contrôle les types MIME, tailles et dimensions.
- Noms de fichiers non prédictibles et contrôle d'accès selon la visibilité.
- Une seule photo par recette.
- Prévoir un stockage local ou un service objet compatible S3 en production ; choix à arbitrer.
- Générer des variantes optimisées pour le Web et Android si nécessaire.

## 3.7 Hors connexion Android

- Stockage local des données nécessaires à la consultation.
- Cache des recettes personnelles et favorites.
- Synchronisation descendante au retour en ligne.
- Aucune file d'attente de modifications locales dans la première version.
- Politique de purge et de mise à jour du cache à définir.
- Chiffrement du stockage local à évaluer selon la sensibilité des données et les capacités de la plateforme.

## 3.8 Sécurité et confidentialité

- Autorisations vérifiées côté serveur pour chaque ressource.
- Séparation stricte entre recettes privées, publiques et non répertoriées.
- E-mail jamais exposé dans les profils publics ou API publiques.
- Mots de passe stockés avec un algorithme de hachage adapté.
- Jetons d'authentification protégés et durée de vie maîtrisée.
- Protection contre les accès directs à des ressources d'autres utilisateurs (IDOR).
- Protection des endpoints d'administration.
- Limitation de débit sur les endpoints sensibles (connexion, vérification e-mail, commentaires).
- Journalisation sans secrets ni données personnelles excessives.
- Politique de suppression/anonymisation des comptes et contenus.
- RGPD : information, droits des personnes, minimisation et durée de conservation à définir.

## 3.9 Qualité et tests recommandés

- JUnit et tests Spring Boot.
- Testcontainers pour PostgreSQL en tests d'intégration.
- Tests unitaires et composants Angular.
- Playwright pour les parcours Web.
- Tests Android sur émulateur et appareils physiques.
- Tests de sécurité des autorisations.
- Tests de génération PDF.
- Tests du cache hors connexion.
- CI GitHub Actions : build, tests, analyse statique et contrôles de qualité.

## 3.10 Choix techniques encore ouverts

- Version de Java et de Spring Boot.
- Maven ou Gradle.
- Version Angular / Ionic / Capacitor.
- Nx ou gestion du monorepo sans Nx.
- Stratégie d'authentification (JWT, cookies sécurisés ou autre).
- Stockage des images et fichiers.
- Hébergement et stratégie de déploiement.
- Stratégie de recherche PostgreSQL (index classiques ou recherche plein texte).
- Outil de génération PDF.
- Stratégie de sauvegarde et restauration.
