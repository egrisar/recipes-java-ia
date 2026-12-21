# Lot 0 — Registre des décisions

Périmètre : application **Web (Angular)** et **Android (Ionic Angular + Capacitor)**. Pas d'iOS.

Légende des statuts :
- **Acquise** : décision validée dans le dossier de cadrage.
- **Recommandée** : proposition de Claude, à valider par le propriétaire du produit.
- **Ouverte** : aucune recommandation ferme, à arbitrer.

Bloquant : lot avant lequel la décision doit être prise.

## 1. Décisions fonctionnelles

| # | Sujet | Statut | Proposition | Bloquant |
|---|---|---|---|---|
| F1 | Ingrédient créé par un utilisateur | Recommandée | Option C : l'ingrédient est utilisable immédiatement par son créateur dans ses propres recettes, il n'apparaît dans le référentiel commun qu'après validation d'un administrateur. Les autres utilisateurs ne le voient pas avant validation. | Lot 3 |
| F2 | Unité personnalisée | Recommandée | Même règle que F1 (option C), avec une unité utilisable immédiatement par son créateur. | Lot 3 |
| F3 | Recette non répertoriée : accès par lien | Recommandée | Option B : accessible uniquement aux utilisateurs connectés et vérifiés qui possèdent le lien. Le lien est un identifiant non devinable. Ce n'est pas une protection suffisante pour un contenu confidentiel (rappelé dans le dossier). | Lot 6 (modèle à figer dès le lot 0) |
| F4 | Suppression de compte : contenus publics | Recommandée | Recettes publiques et commentaires conservés mais anonymisés (auteur affiché « Membre supprimé »). Recettes privées, non répertoriées, notes personnelles et favoris supprimés. Validation juridique à prévoir. | Lot 2 (workflow), arbitrage avant lot 2 |
| F5 | Signalement et modération des commentaires | Recommandée | Signalement par tout compte vérifié. L'auteur de la recette peut masquer un commentaire sur sa recette (statut MASQUÉ, pas de suppression). L'administrateur peut modérer. Les suppressions par administrateur sont journalisées. | Lot 6 |
| F6 | Recherche : ingrédients | Recommandée | Par défaut, les recettes doivent contenir **tous** les ingrédients demandés. Un mode « au moins un » peut être ajouté plus tard. | Lot 4 |
| F7 | Recherche : temps | Recommandée | Filtre sur le temps de préparation uniquement, avec bornes en minutes. | Lot 4 |
| F8 | Recherche : tri et pagination | Recommandée | Tri par pertinence (défaut), nom, date de création. Pagination de 20 résultats par page. | Lot 4 |
| F9 | Recherche : accents et pluriels | Recommandée | Insensible à la casse et aux accents. Pluriels : recherche par préfixe simple, sans lemmatisation dans la première version. | Lot 4 |
| F10 | Notes personnelles | Recommandée | Une seule note éditable par utilisateur et par recette. | Lot 4 |
| F11 | Fiche recette : champs obligatoires | Recommandée | Obligatoires : nom, nombre de personnes, difficulté, au moins une catégorie, au moins un ingrédient, au moins une étape. Facultatifs : photo, description, temps de cuisson et de repos. | Lot 3 |
| F12 | Fiche recette : unités de temps | Recommandée | Temps exprimés en minutes entières. | Lot 3 |
| F13 | Ingrédients : quantité et unité | Recommandée | Quantité facultative (ingrédient « selon goût »). Unité facultative (« 2 œufs »). Précision libre facultative. | Lot 3 |
| F14 | Mode cuisine : navigation | Recommandée | Affichage étape par étape avec boutons précédent et suivant, plus une vue liste complète. | Lot 5 |
| F15 | Mode cuisine : écran allumé | Recommandée | Oui, via un plugin Capacitor, à confirmer par test sur appareil. | Lot 5 |
| F16 | Mode cuisine : cocher les ingrédients | Recommandée | Sans persistance (état local à la session d'affichage). | Lot 5 |
| F17 | PDF : contenu | Recommandée | Recette originale uniquement, sans notes personnelles. Mention de l'auteur et date d'édition ; pas de lien de partage dans la première version. | Lot 5 |
| F18 | Portions | Recommandée | Pas de sélecteur de portions dans la première version. Le critère « quantités inchangées » du lot 3 signifie que les quantités stockées ne sont jamais modifiées. | Lot 3 |
| F19 | Favori sur sa propre recette | Recommandée | Interdit. Un favori ne concerne que les recettes publiques d'autres membres. | Lot 4 |
| F20 | Recette favorite dépubliée | Recommandée | Le favori est supprimé automatiquement quand la recette n'est plus publique. Sur Android, la copie locale est purgée à la synchronisation suivante. | Lot 6 |
| F21 | Utilisateur non vérifié | Recommandée | Peut créer et modifier ses recettes privées et ses notes. Ne peut ni publier, ni commenter, ni ajouter de favori. Ne peut pas consulter les profils publics en tant qu'auteur d'action. | Lot 2 |
| F22 | Recherche sans compte (Web) | Ouverte | À trancher : recherche publique accessible aux visiteurs, ou fiche seulement. Recommandation : recherche accessible. | Lot 6 |
| F23 | Référentiel initial | Ouverte | Qui fournit les catégories, ingrédients et unités de départ, et sous quelle forme. | Lot 3 |
| F24 | Photos : contraintes | Ouverte | Formats acceptés (JPEG, PNG, WebP), taille maximale, dimensions de variantes. Proposition à finaliser au lot 3. | Lot 3 |
| F25 | Accessibilité | Ouverte | Niveau cible à confirmer (WCAG 2.1 AA proposé). | Lot 1 |
| F26 | Langue | Ouverte | Français uniquement dans la première version (hypothèse à confirmer). | Lot 1 |
| F27 | Maquettes | Ouverte | Non fournies. Les écrans du lot 1 se limitent à une structure minimale. | Lot 1 (maquettes avant lot 3) |

## 2. Décisions techniques

| # | Sujet | Statut | Proposition | Bloquant |
|---|---|---|---|---|
| T1 | Stratégie d'authentification | Recommandée | Access token JWT de courte durée (15 min) et refresh token opaque à rotation. Web : refresh token dans un cookie HttpOnly, Secure, SameSite. Android : refresh token dans un stockage sécurisé natif. Protection CSRF sur le cookie. | Lot 2 |
| T2 | Java et Spring Boot | Ouverte | Java LTS récente (21 ou version LTS en vigueur à l'initialisation), Spring Boot en version stable la plus récente. Versions à vérifier au moment du lot 1. | Lot 1 |
| T3 | Maven ou Gradle | Recommandée | Maven, plus simple à lire pour un projet de cette taille. | Lot 1 |
| T4 | Angular, Ionic, Capacitor | Ouverte | Versions stables les plus récentes à la date d'initialisation, en vérifiant la compatibilité entre Angular, Ionic et Capacitor. | Lot 1 |
| T5 | Nx ou monorepo sans Nx | Recommandée | Monorepo sans Nx. Ajout possible plus tard. | Lot 1 |
| T6 | Stockage des images | Reportée au lot 3 | Stockage objet compatible S3 (à choisir au lot 3). Le lot 1 n'inclut pas MinIO : les images Docker MinIO n'étaient plus accessibles lors de la mise en place (décision validée le 21 décembre 2026). | Lot 3 |
| T7 | Hébergement | Ouverte | À définir avant le premier déploiement. Non bloquant pour le lot 1. | Lot 9 |
| T8 | Génération PDF | Recommandée | Côté backend, pour un rendu identique et un contrôle des droits. Bibliothèque à évaluer au lot 5. | Lot 5 |
| T9 | Recherche PostgreSQL | Recommandée | Index B-tree et index GIN (pg_trgm et unaccent) pour la recherche par nom, et index sur les tables de liaison pour ingrédients et catégories. Recherche plein texte ultérieure si nécessaire. | Lot 4 |
| T10 | Cache Android | Recommandée | Base SQLite locale en lecture seule, via un plugin Capacitor, avec un champ de version par recette. | Lot 8 (anticipé au lot 0) |
| T11 | Chiffrement du cache local | Ouverte | À évaluer au lot 8, selon les capacités du plugin de stockage retenu. | Lot 8 |
| T12 | Sauvegarde et supervision | Ouverte | À définir au lot 9. | Lot 9 |

## 3. Points bloquants avant le lot 1

Aucun point ne bloque l'initialisation technique, à condition de valider T2 à T5. Les décisions F1 à F5 et F22 doivent être prises avant le lot 2 ou le lot 3 selon leur impact, comme indiqué ci-dessus.

## 4. Statut après validation

| # | Décision | Statut |
|---|---|---|
| F1 | Ingrédient créé par un utilisateur : utilisable par le créateur, validation administrateur avant diffusion | Validée |
| F2 | Unité personnalisée : même règle que F1 | Validée |
| F3 | Recette non répertoriée : accès par lien réservé aux membres vérifiés | Validée |
| F4 | Suppression de compte : contenus publics anonymisés, validation juridique à prévoir | Validée |
| F5 | Signalement et modération des commentaires : signalement par membre vérifié, masquage par l'auteur, modération administrateur, journal d'audit | Validée |
| F22 | Recherche publique accessible aux visiteurs Web | Validée |
| D-LOT4 | Favoris déplacés du lot 4 au lot 6 | Validée |
| T1 à T12 | Choix techniques proposés | Validés (les versions de T2 à T4 restent à vérifier au lot 1) |


## 5. Clôture du lot 0

Critères de sortie du dossier : décisions bloquantes arbitrées, parcours critiques décrits, règles de confidentialité et de droits explicites, backlog du lot 1 prêt. Lot 0 considéré comme clos.
