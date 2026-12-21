# 2. Spécifications fonctionnelles consolidées

## 2.1 Gestion des comptes

### Inscription et connexion
- Inscription avec adresse e-mail et mot de passe.
- Vérification de l'adresse e-mail par lien ou code sécurisé.
- Possibilité de renvoyer l'e-mail de vérification.
- Connexion et déconnexion.
- Mot de passe oublié et réinitialisation.
- Adresse e-mail non visible publiquement.
- Les fonctionnalités communautaires nécessitent une adresse vérifiée.
- Les fonctions personnelles autorisées doivent rester accessibles selon les règles d'état du compte.

### Profil
- Pseudo public obligatoire.
- Photo de profil facultative.
- Biographie courte facultative.
- Pays.
- Affichage des recettes publiques du membre.
- Aucune recette privée ou non répertoriée ne doit apparaître sur le profil public.

### Suppression du compte
- Action accessible depuis les paramètres du compte.
- Confirmation explicite et réauthentification si nécessaire.
- Suppression ou anonymisation des données personnelles.
- Suppression des favoris et notes personnelles.
- Traitement des recettes et commentaires publics selon une politique de conservation/anonymisation définie, compatible avec les obligations légales.
- Le comportement exact de conservation des contenus doit être arbitré avant implémentation.

## 2.2 Gestion des recettes

### Champs d'une recette
- Nom.
- Photo unique facultative.
- Description facultative ou obligatoire à préciser.
- Temps de préparation.
- Temps de cuisson.
- Temps de repos.
- Nombre de personnes.
- Difficulté (facile, moyenne, difficile).
- Une ou plusieurs catégories.
- Liste ordonnée d'ingrédients.
- Liste ordonnée d'étapes textuelles.
- Auteur.
- Dates de création et de dernière modification.
- Visibilité : privée, publique ou non répertoriée.
- État de publication/dépublication, si nécessaire.

### Ingrédients
Chaque ligne d'ingrédient comprend au minimum :
- Un ingrédient du référentiel.
- Une quantité.
- Une unité.
- Un ordre d'affichage.
- Une précision facultative (ex. « à température ambiante ») à confirmer.

Le référentiel est commun. L'utilisateur peut créer un ingrédient absent. La règle de validation et de partage des nouveaux ingrédients reste à arbitrer.

### Unités
- Unités prédéfinies communes.
- Possibilité de saisir une unité personnalisée.
- La règle de visibilité et de validation des unités personnalisées reste à arbitrer.
- Les conversions automatiques ne sont pas prévues dans la première version.

### Étapes
- Texte numéroté.
- Ajout, modification, suppression et réorganisation.
- Pas de durée individuelle par étape.

### Photo
- Une seule photo par recette.
- Photo facultative.
- Possibilité de remplacer ou supprimer la photo.
- Image de remplacement si aucune photo n'est présente.
- Les contraintes de taille, format et compression sont à définir techniquement.

### Quantités
- Nombre de personnes d'origine conservé.
- Pas de recalcul automatique des quantités dans la première version.

## 2.3 Visibilité et publication

### Privée
- Visible uniquement par le propriétaire dans son espace personnel.
- Non accessible via les recherches publiques ou un lien public.

### Publique
- Visible dans les recherches communautaires.
- Consultable par les visiteurs Web sans compte.
- Affichée sur le profil public de l'auteur.
- Peut recevoir des commentaires.
- Possède un lien partageable.

### Non répertoriée
- N'apparaît pas dans les recherches publiques.
- N'apparaît pas sur le profil public.
- Le comportement d'accès par lien reste à confirmer : lien accessible à toute personne qui le possède ou accès réservé aux utilisateurs connectés.
- Ne pas considérer le lien comme un mécanisme de sécurité suffisant si le contenu doit être confidentiel.

### Publication
- Publication immédiate après confirmation.
- Pas de validation préalable.
- L'auteur peut dépublier.
- Un administrateur peut retirer une recette publique.
- Une recette dépubliée ou rendue privée ne doit plus être accessible par son ancien lien public.

## 2.4 Carnet personnel

Trois rubriques :
1. **Mes recettes** : recettes créées par l'utilisateur.
2. **Mes favoris** : recettes publiques d'autres membres ajoutées aux favoris.
3. **Mes préférées** : recettes créées par l'utilisateur et marquées comme préférées.

Les favoris sont distincts des préférées. Une recette d'un autre membre est conservée en favori et n'est pas copiée dans le carnet.

### Notes personnelles
- Texte privé par utilisateur et par recette.
- Peut concerner une recette créée par l'utilisateur ou une recette favorite.
- Modifiable et supprimable par son auteur.
- N'altère jamais la recette originale.
- Invisible pour les autres utilisateurs et pour l'auteur original de la recette favorite.

## 2.5 Recherche et navigation

Critères disponibles et combinables :
- Nom de recette.
- Une ou plusieurs catégories.
- Un ou plusieurs ingrédients.
- Temps de préparation.
- Difficulté.

À préciser dans la conception détaillée :
- Recherche partielle ou exacte.
- Inclusion de recettes selon qu'elles contiennent tous les ingrédients demandés ou au moins un.
- Bornes de durée et filtres rapides.
- Tri (nom, date, pertinence, etc.).
- Pagination et comportement mobile.

## 2.6 Communauté

- Découverte et recherche de recettes publiques.
- Consultation de profils publics.
- Ajout/retrait de favoris.
- Commentaires sur recettes publiques.
- Modification/suppression de ses propres commentaires.
- Pas de notes par étoiles.
- Pas d'abonnements entre membres.
- Pas de messagerie privée.
- Pas de fil d'actualité complexe.
- Pas de notifications.

### Modération
- L'administrateur peut consulter et supprimer/modérer les commentaires.
- L'administrateur peut retirer une recette publique.
- Le signalement par les utilisateurs n'a pas encore été confirmé ; prévoir de le préciser avant développement du workflow de modération.

## 2.7 Mode cuisine et PDF

### Mode cuisine
- Présentation épurée.
- Ingrédients et quantités lisibles.
- Étapes numérotées faciles à consulter.
- Navigation simple entre les étapes.
- Interface adaptée aux petits et grands écrans.
- Fonctionne hors connexion pour les recettes stockées localement sur Android.

### Export PDF
- Export d'une recette en PDF.
- Format A4 imprimable.
- Contenu : nom, photo si présente, description, temps, nombre de personnes, difficulté, catégories, ingrédients et étapes.
- Les notes personnelles ne sont pas incluses par défaut dans le PDF partagé de la recette ; option à confirmer si export personnel.

## 2.8 Administration

Accès réservé au rôle administrateur.

Fonctions :
- Consulter, désactiver et supprimer des comptes.
- Consulter et retirer des recettes publiques.
- Consulter, modérer et supprimer des commentaires.
- Créer, modifier et désactiver des catégories.
- Gérer les illustrations des catégories.
- Ajouter, modifier et désactiver des ingrédients.
- Ajouter, modifier et désactiver des unités.
- Traçabilité des actions sensibles recommandée.

La suppression d'un référentiel déjà utilisé doit être contrôlée : préférer une désactivation ou un archivage afin de préserver l'historique des recettes.

## 2.9 Hors connexion Android

- Les recettes personnelles déjà téléchargées localement sont consultables.
- Les recettes favorites déjà téléchargées localement sont consultables.
- Le mode cuisine fonctionne sur ces recettes.
- Lecture seule : aucune création, modification, suppression, publication, commentaire ou changement de favori hors connexion.
- Actualisation des données au retour de la connexion.
- Indiquer clairement la date de dernière synchronisation et l'éventuelle obsolescence des données.
- Les données non répertoriées ne sont pas incluses dans le périmètre hors connexion par défaut.

## 2.10 Hors périmètre première version

- Import de recettes depuis PDF, images ou sites Web.
- Liste de courses.
- Calcul automatique des quantités selon le nombre de personnes.
- Informations nutritionnelles.
- Coût des recettes.
- Astuces/conseils dans un champ dédié.
- Photos multiples par recette.
- Notation par étoiles.
- Notifications push, internes ou d'activité par e-mail.
- Gestion des appareils connectés et déconnexion à distance.
- Abonnements, messagerie privée et fil social complexe.
- Copie d'une recette d'un autre membre dans son propre carnet.
