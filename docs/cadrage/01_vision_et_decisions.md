# 1. Vision et décisions produit

## 1.1 Vision

L'application est avant tout **un carnet de recettes personnel enrichi par une communauté de partage**.

La gestion personnelle des recettes est le cœur du produit. Les fonctions communautaires apportent de la découverte et du partage, mais l'application doit rester utile à une personne qui n'utilise pas ces fonctions.

Trois piliers :
1. **Mon carnet** : créer, organiser, modifier et retrouver ses recettes.
2. **Ma cuisine** : consulter facilement ingrédients, quantités et étapes, notamment avec un mode cuisine.
3. **La communauté** : découvrir des recettes publiques, les ajouter aux favoris et les commenter.

## 1.2 Publics et plateformes

- Application Web en Angular.
- Application Android en Ionic Angular avec Capacitor.
- Backend commun Java / Spring Boot.
- Base de données commune PostgreSQL.
- Les fonctionnalités sont globalement identiques sur Web et Android, avec des interfaces adaptées à chaque support.
- Sur le Web, les recettes publiques sont consultables sans compte.
- Android doit permettre la consultation hors connexion de recettes déjà disponibles localement, en lecture seule.

## 1.3 Décisions fonctionnelles validées

### Carnet, recettes et visibilité
1. Le produit est un carnet de recettes enrichi, avec gestion personnelle au premier plan.
2. Une recette découverte chez un autre membre reste liée à son auteur. L'utilisateur peut l'ajouter à ses favoris, mais ne la copie pas dans son carnet.
3. Les catégories sont prédéfinies dans la première version.
4. Une recette peut appartenir à plusieurs catégories.
5. La recherche doit proposer tous les critères suivants : nom, catégorie, ingrédient, temps de préparation et difficulté. Les critères peuvent être combinés.
6. La fiche recette comprend : nom, photo, description, temps de préparation, temps de cuisson, temps de repos, nombre de personnes, difficulté, ingrédients avec quantités et unités, étapes numérotées, catégories, auteur, date de création et date de dernière modification.
7. Trois niveaux de visibilité sont prévus : privée, publique et non répertoriée.
8. Une seule photo par recette.
9. Les ingrédients proviennent d'un référentiel commun, mais un utilisateur peut saisir un nouvel ingrédient absent du référentiel.
10. Les unités proviennent d'un référentiel prédéfini, avec possibilité de saisir une unité personnalisée.
11. Les quantités ne sont pas recalculées automatiquement selon le nombre de personnes dans la première version.
12. Les étapes sont des textes numérotés uniquement. Pas de durée individuelle par étape.
13. Chaque utilisateur peut ajouter des notes personnelles privées à ses recettes et à ses recettes favorites, sans modifier la recette originale.
14. Pas de champ spécifique « astuces et conseils » dans la première version.
15. Pas d'informations nutritionnelles dans la première version.
16. Pas de gestion du coût des recettes dans la première version.

### Communauté
17. Les utilisateurs peuvent publier des commentaires sur les recettes publiques. Ils peuvent modifier et supprimer leurs propres commentaires.
18. Pas de notation par étoiles dans la première version.
19. La publication d'une recette publique est immédiate, sans validation préalable. L'auteur peut dépublier. Un administrateur peut retirer une recette qui enfreint les règles.
20. Le profil public comprend : pseudo, photo facultative, biographie facultative et pays. L'adresse e-mail reste privée. Le profil affiche les recettes publiques de son propriétaire, jamais ses recettes privées.
21. L'adresse e-mail doit être vérifiée avant l'accès aux fonctions communautaires (publication, commentaire, favoris).
22. Chaque utilisateur peut demander la suppression définitive de son compte depuis l'application, avec confirmation explicite et traitement approprié de ses données, contenus publics et obligations légales.
23. Pas de gestion des appareils connectés dans la première version. Une déconnexion sur l'appareil courant suffit.
24. Les recettes publiques sont consultables sur le Web sans authentification. Un compte vérifié est nécessaire pour interagir.
25. Chaque recette publique dispose d'un lien partageable. Si elle devient privée ou est dépubliée, le lien ne doit plus donner accès au contenu.
26. Pas d'importation de recettes dans la première version : saisie manuelle uniquement.
27. Chaque recette peut être exportée en PDF, avec une mise en page imprimable A4.
28. Pas de liste de courses dans la première version.
29. Trois espaces distincts dans le carnet : « Mes recettes », « Mes favoris » (recettes publiques d'autres membres) et « Mes préférées » (recettes créées par l'utilisateur et marquées comme préférées).
30. Les catégories sont illustrées par des icônes ou illustrations.

### Expérience et administration
31. Ambiance graphique souhaitée : chaleureuse et familiale, couleurs douces (ex. crème, terracotta, vert sauge), photos mises en valeur.
32. Un mode cuisine est prévu : affichage épuré, ingrédients et quantités lisibles, étapes faciles à consulter, navigation simple, adapté aux smartphones et tablettes.
33. Pas de notifications dans la première version : ni push, ni notifications internes, ni e-mails d'activité communautaire. Les e-mails indispensables au compte restent prévus.
34. Un espace d'administration complet est prévu : gestion des utilisateurs, recettes publiques, commentaires, catégories, ingrédients et unités.
35. Les interfaces Web et Android proposent les mêmes fonctionnalités globales, adaptées à leur support.

## 1.4 Principes métier à respecter

- Une recette appartient à un seul propriétaire.
- Seul le propriétaire peut modifier, supprimer, publier ou dépublier sa recette.
- Un favori est une relation entre un utilisateur et une recette, et non une propriété globale de la recette.
- Un utilisateur ne peut avoir qu'un favori actif par recette.
- Une note personnelle appartient à un utilisateur et à une recette ; elle n'est visible que par cet utilisateur.
- Un utilisateur peut modifier ou supprimer ses propres commentaires.
- L'accès aux recettes privées doit être strictement réservé à leur propriétaire et aux administrateurs autorisés selon les règles définies.
- Les recettes non répertoriées ne doivent pas apparaître dans les résultats de recherche publics ni sur les profils publics.
- Les commentaires ne sont ouverts que sur les recettes publiques.
- Aucune note par étoiles, aucun abonnement, aucune messagerie privée, aucun fil d'actualité social complexe et aucune notification dans la première version.

## 1.5 Catégories initiales — proposition à valider

Une première liste peut comprendre :
- Entrées
- Plats principaux
- Accompagnements
- Desserts
- Pâtisseries et viennoiseries
- Petit-déjeuner
- Apéritifs
- Boissons
- Sauces et condiments

La liste exacte, les illustrations et les éventuelles sous-catégories restent à définir. Les catégories sont administrables.

## 1.6 Direction artistique

- Ambiance chaleureuse et familiale.
- Palette de référence possible : crème, terracotta, vert sauge.
- Photographies de recettes mises en valeur.
- Typographie et composants lisibles.
- Navigation claire, cohérente entre Web et Android.
- Les maquettes graphiques ne sont pas incluses dans ce dossier. Elles devront être fournies ou conçues séparément avant validation détaillée des écrans.
