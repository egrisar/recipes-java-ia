# 6. Points restant à arbitrer

Les points ci-dessous ne remettent pas en cause les décisions déjà retenues. Ils doivent être précisés avant les lots concernés.

## 6.1 Décisions fonctionnelles prioritaires

### 1. Ingrédients créés par les utilisateurs
Lorsqu'un utilisateur saisit un ingrédient absent du référentiel :
- Option A : il devient immédiatement commun à tous.
- Option B : il reste personnel à son créateur.
- Option C : il est proposé au référentiel commun et doit être validé par un administrateur.

Recommandation provisoire : option C, pour limiter les doublons et les erreurs de saisie, mais cela ajoute une étape de gestion.

### 2. Unités personnalisées
Lorsqu'un utilisateur saisit une unité personnalisée :
- Option A : unité immédiatement partagée.
- Option B : unité personnelle.
- Option C : unité soumise à validation avant d'intégrer le référentiel commun.

À décider conjointement avec la politique des ingrédients.

### 3. Recettes non répertoriées
- Option A : accessibles à toute personne possédant le lien, sans connexion.
- Option B : accessibles uniquement aux utilisateurs connectés possédant le lien.
- Option C : autre règle à préciser.

Attention : « non répertoriée » signifie normalement que le contenu n'apparaît pas dans les recherches, mais n'est pas nécessairement confidentiel.

### 4. Suppression du compte et contenus publics
Définir si les recettes et commentaires publics :
- sont supprimés ;
- sont anonymisés et conservés ;
- ou suivent une règle différente selon le type de contenu.

La règle doit être cohérente avec les attentes utilisateur et les obligations légales applicables.

### 5. Commentaires et modération
À préciser :
- l'utilisateur peut-il signaler un commentaire ?
- l'auteur de la recette peut-il masquer un commentaire ou seulement le signaler ?
- quels statuts de modération ?
- les commentaires supprimés sont-ils conservés dans un journal d'audit ?

### 6. Détails de recherche
À préciser :
- recherche d'un ingrédient : recettes contenant tous les ingrédients sélectionnés ou au moins l'un d'eux ;
- filtres de temps : durée de préparation seule ou durée totale ;
- tri des résultats ;
- recherche insensible aux accents et aux pluriels ;
- pagination et nombre de résultats.

### 7. Notes personnelles
Confirmer :
- une seule note par utilisateur et par recette, modifiable ;
- ou plusieurs notes datées par recette.
Recommandation : une note éditable par recette pour la première version.

### 8. Fiche recette
À préciser :
- description obligatoire ou facultative ;
- temps exprimés en minutes ;
- difficulté obligatoire ou facultative ;
- quantité facultative ou obligatoire pour chaque ingrédient ;
- possibilité d'un ingrédient sans unité ;
- champs facultatifs pour les ingrédients « selon goût ».

### 9. Mode cuisine
À préciser :
- navigation par étape ou liste complète ;
- maintien de l'écran allumé (si techniquement possible et souhaité) ;
- possibilité de cocher les ingrédients (sans persistance ou avec persistance).

### 10. PDF
À préciser :
- PDF de la recette originale uniquement ou inclusion des notes personnelles dans un export privé ;
- présence de l'auteur, date d'édition et lien de partage ;
- charte graphique définitive.

## 6.2 Décisions techniques à confirmer

- Version Java et Spring Boot.
- Maven ou Gradle.
- Version Angular, Ionic et Capacitor.
- Nx ou monorepo sans Nx.
- Stratégie d'authentification et de gestion des tokens.
- Hébergement des images (stockage objet ou autre).
- Hébergement de PostgreSQL et du backend.
- Stratégie de déploiement et environnements.
- Génération PDF côté backend ou frontend.
- Stratégie de cache et stockage local Android.
- Sauvegarde, restauration et supervision.

## 6.3 Maquettes

Aucune maquette graphique n'est intégrée à ce dossier. Les maquettes existantes, si elles existent, devront être fournies séparément et examinées avant de figer les écrans et le backlog UI.

## 6.4 Priorisation recommandée

À arbitrer avant le lot 3 :
- partage/validation des ingrédients ;
- partage/validation des unités ;
- règles de visibilité des recettes non répertoriées ;
- suppression du compte et traitement des contenus.

À arbitrer avant le lot 4 :
- logique détaillée des filtres ;
- format des notes personnelles.

À arbitrer avant le lot 5 :
- détails du mode cuisine ;
- contenu final du PDF.

À arbitrer avant le lot 6 :
- signalement et modération des commentaires ;
- règles définitives d'accès aux recettes non répertoriées.
