# Lot 0 — Dépôt, environnements, versions et backlog

## 1. Structure du dépôt

Monorepo sans Nx (T5).

```text
/
├── apps/
│   ├── web/                  # Angular
│   └── mobile/               # Ionic Angular + Capacitor (Android uniquement)
├── backend/                  # Spring Boot (Maven)
├── docs/
│   ├── cadrage/              # Dossier de cadrage et lots 0
│   ├── architecture/
│   └── decisions/            # ADR (une décision technique par fichier)
├── infrastructure/
│   ├── docker/               # Docker Compose local (PostgreSQL, MinIO, Mailpit)
│   └── deployment/
├── contracts/
│   └── openapi.yaml
├── .github/workflows/
├── .gitignore
└── README.md
```

Le dépôt ne contient aucun secret. Les variables d'environnement sont documentées dans `.env.example`.

## 2. Environnements

| Environnement | Usage | Données |
|---|---|---|
| Local | Développement (Docker Compose) | Jeu de données de démonstration |
| Test (CI) | Tests d'intégration (Testcontainers) | Éphémères |
| Préproduction | Validation avant mise en production | Anonymisées |
| Production | Utilisateurs réels | Réelles |

Hébergement à définir (T7). Ne bloque pas le lot 1.

## 3. Branches et livraison

- Branche principale : `main`, toujours déployable.
- Branches courtes : `feature/<lot>-<sujet>`, `fix/<sujet>`.
- Revue par pull request, CI verte obligatoire avant fusion.
- Messages de commit : Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `chore:`).
- Tag de version par jalon (voir jalons du dossier).

## 4. Versions à valider au lot 1

Les versions ne sont pas figées ici. Elles doivent être vérifiées à la date d'initialisation, car elles évoluent.

| Composant | Exigence | À confirmer |
|---|---|---|
| Java | LTS en vigueur | Version exacte |
| Spring Boot | Stable la plus récente | Version exacte |
| PostgreSQL | Version majeure supportée | Version exacte |
| Angular | Stable la plus récente, LTS si disponible | Version exacte |
| Ionic Angular | Compatible avec Angular retenu | Version exacte |
| Capacitor | Compatible avec Ionic retenu, cible Android | Version exacte |
| Node.js | Version LTS requise par Angular et Ionic | Version exacte |
| Maven | Stable | Version exacte |
| Docker Compose | Stable | Version exacte |

## 5. Definition of Done (commune à tous les lots)

- Code relu et fusionné dans `main` par pull request.
- Tests unitaires et d'intégration ajoutés et exécutés, résultats réels rapportés.
- Autorisations testées pour chaque ressource nouvelle.
- Contrat OpenAPI à jour.
- Migration Flyway versionnée si le schéma change.
- Documentation mise à jour (README du lot, ADR si décision technique).
- Aucun secret, aucune donnée personnelle dans les logs.
- Parcours vérifiés sur navigateur (Web) et émulateur Android pour les fonctions concernées.

## 6. Backlog priorisé

Chaque lot a des critères d'acceptation. Ils reprennent ceux du dossier et les précisent. Les identifiants F et T renvoient au registre des décisions.

### Lot 1 — Socle technique
- S1.1 Initialiser le backend Spring Boot avec PostgreSQL, Flyway, validation, gestion d'erreurs RFC 7807, springdoc. Critère : l'application démarre, une route de santé répond, une erreur de validation renvoie un problème normalisé.
- S1.2 Initialiser Angular Web. Critère : la page d'accueil s'affiche et appelle une route de test.
- S1.3 Initialiser Ionic Angular + Capacitor Android. Critère : l'application se lance sur émulateur et appelle une route de test.
- S1.4 Docker Compose local (PostgreSQL, MinIO, Mailpit). Critère : `docker compose up` démarre les services.
- S1.5 GitHub Actions : build et tests des trois composants. Critère : pipeline verte sur `main`.
- S1.6 Gestion des configurations et secrets, `.env.example`. Critère : aucun secret dans le dépôt.

### Lot 2 — Comptes et authentification
- S2.1 Inscription, vérification de l'e-mail, renvoi, connexion, déconnexion (T1). Critère : parcours P1 réussi sur Web et Android.
- S2.2 Mot de passe oublié et réinitialisation. Critère : lien à usage unique, expiration.
- S2.3 Profil public (pseudo, photo facultative, biographie, pays) et paramètres privés. Critère : l'e-mail n'apparaît dans aucune réponse publique.
- S2.4 Rôles USER et ADMIN, protection des endpoints. Critère : tests d'autorisation réussis.
- S2.5 Limitation de débit sur les endpoints sensibles. Critère : réponse 429 après le seuil défini.
- S2.6 Suppression de compte (F4, P8). Critère : demande confirmée, réauthentification, traitement conforme à F4, purge du cache Android.

### Lot 3 — Référentiels et recettes
- S3.1 CRUD catégories et illustrations (lecture publique, écriture administrateur au lot 7). Critère : une catégorie désactivée reste rattachée aux recettes existantes.
- S3.2 Ingrédients : recherche, création avec statut PENDING (F1). Critère : un ingrédient en attente n'est visible que par son créateur.
- S3.3 Unités prédéfinies et unités personnalisées (F2). Critère : même règle que S3.2.
- S3.4 CRUD recettes, visibilité PRIVATE par défaut. Critère : seul le propriétaire modifie ou supprime sa recette ; un autre utilisateur reçoit 404.
- S3.5 Photo unique (T6, F24). Critère : formats, taille et dimensions contrôlés côté serveur ; suppression et remplacement possibles.
- S3.6 Ingrédients et étapes ordonnés (F13). Critère : réordonnancement sans doublon d'ordre.
- S3.7 Temps, portions, difficulté (F11, F12, F18). Critère : quantités identiques quelle que soit la consultation.

### Lot 4 — Carnet personnel et recherche
- S4.1 Écrans Mes recettes, Mes préférées (recettes propres marquées). Critère : listes distinctes, pas de doublon.
- S4.2 Notes personnelles (F10). Critère : invisibles pour les autres, n'altèrent pas la recette.
- S4.3 Recherche combinée : nom, catégories, ingrédients (F6), temps de préparation (F7), difficulté. Critère : résultats cohérents avec les combinaisons testées.
- S4.4 Tri et pagination (F8), recherche insensible aux accents (F9). Critère : tests sur jeux de données représentatifs.
- S4.5 Navigation par catégories illustrées. Critère : les catégories multiples sont visibles.
- S4.6 Favoris : déplacé au lot 6 (D-LOT4, validé).

### Lot 5 — Consultation et expérience culinaire
- S5.1 Fiche recette détaillée, responsive, accessible (F25). Critère : lisible sur téléphone, tablette et ordinateur.
- S5.2 Mode cuisine (F14, F15, F16). Critère : navigation entre étapes, écran maintenu allumé sur Android, utilisable pendant la préparation.
- S5.3 Génération PDF A4 (T8, F17). Critère : rendu imprimable, avec et sans photo.

### Lot 6 — Communauté de partage
- S6.1 Publication et dépublication (P3, P4). Critère : visibilité modifiée immédiatement, lien public inactif après dépublication.
- S6.2 Visibilité non répertoriée (F3). Critère : absente des recherches et des profils publics ; accessible seulement aux connectés possédant le lien.
- S6.3 Pages publiques sans compte (Web). Critère : consultation sans authentification, sans e-mail exposé.
- S6.4 Recherche publique (F22). Critère : seules les recettes publiques apparaissent.
- S6.5 Profils publics. Critère : seules les recettes publiques du membre sont listées.
- S6.6 Favoris communautaires (F19, F20, D-LOT4 validé : déplacé depuis le lot 4). Critère : pas de copie, favori supprimé si recette dépubliée.
- S6.7 Commentaires et gestion par l'auteur (F5). Critère : commentaires uniquement sur recettes publiques, modification et suppression par l'auteur.
- S6.8 Signalement de commentaire (F5, validée). Critère : un signalement unique par utilisateur et par commentaire.

### Lot 7 — Administration et modération
- S7.1 Tableau de bord administrateur.
- S7.2 Gestion des utilisateurs (désactivation, suppression).
- S7.3 Retrait de recettes publiques.
- S7.4 Modération des commentaires et traitement des signalements (F5).
- S7.5 Validation des ingrédients et unités en attente (F1, F2). Critère : un référentiel désactivé ne casse pas les recettes existantes.
- S7.6 Journal d'audit des actions sensibles. Critère : aucune donnée personnelle dans les métadonnées.

### Lot 8 — Android hors connexion (lecture seule)
- S8.1 Stockage local SQLite des recettes personnelles et favorites (T10). Critère : consultation en mode avion.
- S8.2 Synchronisation descendante et version par recette. Critère : retour en ligne déclenche la mise à jour.
- S8.3 Indication de la date de dernière synchronisation. Critère : affichée sur la liste et la fiche.
- S8.4 Mode cuisine hors connexion. Critère : fonctionne sur les recettes synchronisées.
- S8.5 Purge du cache à la déconnexion et à la suppression de favori (F20). Critère : aucune donnée d'un compte visible après déconnexion.
- S8.6 Chiffrement local (T11), à évaluer. Critère : décision documentée.

### Lot 9 — Qualité, sécurité, mise en production
- S9.1 Tests d'intégration backend (Testcontainers), tests d'API, tests d'autorisation sur recettes privées et non répertoriées.
- S9.2 Tests end-to-end Web (Playwright).
- S9.3 Tests Android sur émulateur et appareil physique.
- S9.4 Tests de suppression de compte, de génération PDF et de cache hors connexion.
- S9.5 Analyse de sécurité et des dépendances.
- S9.6 Sauvegarde, restauration, supervision (T12). Critère : restauration testée.
- S9.7 Déploiement Web, backend, Android, documentation d'exploitation.

## 7. Points de décision de cadrage

- D-LOT4 : validé. Favoris déplacés au lot 6.
- D-MAQ : fournir les maquettes avant le lot 3, ou concevoir un jeu d'écrans minimal.
- D-REF : fournir les données initiales du référentiel avant le lot 3 (F23).
