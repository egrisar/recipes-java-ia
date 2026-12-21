# 4. Modèle de données conceptuel initial

Ce modèle est une base de discussion et devra être précisé au lot 0. Il ne constitue pas encore un schéma SQL définitif.

## 4.1 Entités principales

### User
- id
- email (unique, privé)
- password_hash
- email_verified_at
- status (actif, désactivé, suppression en cours, etc.)
- role (utilisateur, administrateur)
- created_at
- updated_at
- deleted_at ou mécanisme d'anonymisation à définir

### UserProfile
- user_id
- public_pseudo
- profile_photo
- biography
- country_id

Le profil public ne doit jamais exposer l'e-mail.

### Recipe
- id
- owner_user_id
- title
- description
- photo_reference
- preparation_time
- cooking_time
- resting_time
- servings
- difficulty
- visibility (PRIVATE, PUBLIC, UNLISTED)
- publication_status ou published_at
- created_at
- updated_at

### Category
- id
- name
- description éventuelle
- illustration_reference
- active
- sort_order

### RecipeCategory
- recipe_id
- category_id

Relation plusieurs-à-plusieurs.

### Ingredient
- id
- name
- normalized_name
- active
- created_by_user_id éventuel
- validation_status éventuel

La politique de partage/validation des nouveaux ingrédients reste à arbitrer.

### Unit
- id
- name
- symbol
- unit_type éventuel
- active
- created_by_user_id éventuel
- validation_status éventuel

La politique de partage/validation des unités personnalisées reste à arbitrer.

### RecipeIngredient
- id
- recipe_id
- ingredient_id
- quantity
- unit_id ou unité libre
- display_order
- note éventuelle à confirmer

### RecipeStep
- id
- recipe_id
- instruction
- display_order

### Favorite
- user_id
- recipe_id
- created_at

Contrainte unique sur (user_id, recipe_id).

### RecipePreference
- user_id
- recipe_id
- created_at

Concerne uniquement les recettes dont l'utilisateur est propriétaire. Contrainte unique sur (user_id, recipe_id).

### PersonalRecipeNote
- id
- user_id
- recipe_id
- content
- created_at
- updated_at

Une note par utilisateur et recette peut suffire pour la première version ; à confirmer.

### Comment
- id
- recipe_id
- author_user_id
- content
- status (visible, modéré, supprimé, etc.)
- created_at
- updated_at

### Country
- id
- name
- code

## 4.2 Relations principales

- User 1—N Recipe.
- User 1—1 UserProfile.
- Recipe N—N Category via RecipeCategory.
- Recipe 1—N RecipeIngredient.
- Ingredient 1—N RecipeIngredient.
- Unit 1—N RecipeIngredient.
- Recipe 1—N RecipeStep.
- User N—N Recipe via Favorite.
- User N—N ses propres Recipe via RecipePreference.
- User 1—N PersonalRecipeNote.
- Recipe 1—N PersonalRecipeNote.
- User 1—N Comment.
- Recipe 1—N Comment.

## 4.3 Contraintes métier à implémenter

- Un utilisateur ne peut modifier que ses propres recettes.
- Les recettes publiques sont consultables sans authentification sur le Web.
- Les recettes privées sont strictement réservées à leur propriétaire.
- Les recettes non répertoriées sont exclues des recherches publiques et profils publics.
- Les commentaires sont possibles uniquement sur les recettes publiques et par un compte vérifié.
- Un utilisateur ne peut créer qu'un favori actif par recette.
- Une préférence « préférée » ne peut concerner que ses propres recettes.
- Les notes personnelles sont privées.
- Les suppressions de référentiels utilisés doivent préserver l'intégrité historique.
- Les quantités ne sont pas recalculées automatiquement.
