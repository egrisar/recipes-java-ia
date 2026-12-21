# 5. Découpage du développement en lots

## 5.1 Principes de lotissement

- Développer progressivement et valider chaque lot.
- Le carnet personnel doit être utilisable avant que la communauté soit terminée.
- Le backend et les contrats de données sont conçus pour les deux clients.
- Les besoins hors connexion sont anticipés dès la conception, même si leur réalisation intervient plus tard.
- Ne pas démarrer un lot sans critères d'acceptation et dépendances identifiés.

## 5.2 Vue synthétique

| Lot | Intitulé | Résultat principal |
|---|---|---|
| 0 | Cadrage et préparation | Spécifications, architecture et dépôt prêts |
| 1 | Socle technique | Applications et backend opérationnels |
| 2 | Comptes et authentification | Comptes et profils fonctionnels |
| 3 | Référentiels et recettes | Création et gestion des recettes |
| 4 | Carnet personnel | Organisation, favoris, préférées, notes et recherche |
| 5 | Consultation et expérience culinaire | Fiches, mode cuisine et PDF |
| 6 | Communauté de partage | Publication, découverte, commentaires et liens |
| 7 | Administration et modération | Back-office de gestion |
| 8 | Android hors connexion | Cache local en lecture seule |
| 9 | Qualité et mise en production | Application testée et déployée |

## 5.3 Détail des lots

### Lot 0 — Cadrage et préparation

Objectif : rendre le projet directement développable à partir du présent dossier, sans dépendance à un ancien dépôt.

Tâches :
- Lire et consolider les documents de cadrage.
- Lister les ambiguïtés et les faire arbitrer.
- Définir les parcours utilisateurs.
- Définir le modèle de données détaillé.
- Définir les règles d'accès et de visibilité.
- Définir les contrats API et conventions d'erreur.
- Valider les versions et outils.
- Définir la structure du dépôt.
- Définir les environnements et la stratégie de branches.
- Définir les critères d'acceptation des lots suivants.

Livrables :
- Spécifications détaillées.
- Diagrammes de parcours et modèle de données.
- Architecture validée.
- Structure de dépôt.
- Backlog priorisé.
- Décisions techniques documentées.

Critères de sortie :
- Les décisions bloquantes sont arbitrées.
- Les parcours critiques sont décrits.
- Les règles de confidentialité et de droits sont explicites.
- Le backlog du lot 1 est prêt.

### Lot 1 — Socle technique et infrastructure

Objectif : disposer d'un environnement exécutable et reproductible.

Backend :
- Initialiser Spring Boot.
- Configurer PostgreSQL.
- Ajouter Flyway.
- Mettre en place les premières API.
- Configurer validation et gestion d'erreurs.
- Générer/documenter OpenAPI.

Clients :
- Initialiser Angular Web.
- Initialiser Ionic Angular + Capacitor.
- Mettre en place navigation et structure de base.
- Configurer les environnements.

Infrastructure :
- Docker Compose local.
- GitHub Actions.
- Gestion des variables et secrets.
- Logs et configuration.

Critères de sortie :
- Les trois composants démarrent.
- Le backend communique avec PostgreSQL.
- Les clients peuvent appeler une API de test.
- Build et tests de base passent en CI.

### Lot 2 — Comptes et authentification

Tâches :
- Inscription, connexion et déconnexion.
- Vérification et renvoi de vérification e-mail.
- Mot de passe oublié et réinitialisation.
- Rôles utilisateur et administrateur.
- Profil public et paramètres privés.
- Protection des endpoints.
- Suppression de compte avec workflow défini.

Critères de sortie :
- Parcours de compte testés sur Web et Android.
- E-mail privé.
- Accès communautaire bloqué tant que l'e-mail n'est pas vérifié.
- Tests d'autorisation réussis.

### Lot 3 — Référentiels et gestion des recettes

Tâches :
- CRUD catégories et illustrations.
- CRUD ingrédients et recherche dans le référentiel.
- Saisie d'un nouvel ingrédient.
- CRUD unités prédéfinies et saisie d'unité personnalisée.
- CRUD recettes.
- Gestion d'une photo unique.
- Gestion des temps, portions et difficulté.
- Gestion ordonnée des ingrédients et étapes.
- Gestion de la visibilité privée par défaut.

Critères de sortie :
- Un utilisateur peut créer, modifier et supprimer ses propres recettes.
- Les autres utilisateurs ne peuvent pas modifier ces recettes.
- Les catégories multiples sont opérationnelles.
- Les quantités restent inchangées quel que soit le nombre de portions affiché.

### Lot 4 — Carnet personnel et recherche

Tâches :
- Écrans Mes recettes, Mes favoris et Mes préférées.
- Ajouter/retirer un favori.
- Marquer/démarquer ses recettes préférées.
- Ajouter/modifier/supprimer une note personnelle.
- Recherche par nom, catégories, ingrédients, temps et difficulté.
- Combinaison des filtres.
- Navigation par catégories illustrées.

Critères de sortie :
- Les trois listes sont distinctes.
- Les notes restent privées.
- Les favoris ne créent pas de copie.
- Les filtres combinés donnent des résultats cohérents.

### Lot 5 — Consultation et expérience culinaire

Tâches :
- Fiche recette détaillée.
- Mode cuisine.
- Affichage responsive et accessible.
- Gestion des photos.
- Génération PDF A4.
- Vérification des exports avec et sans photo.

Critères de sortie :
- Une recette est lisible sur mobile, tablette et ordinateur.
- Le mode cuisine est utilisable pendant la préparation.
- Le PDF est imprimable et reprend les informations prévues.

### Lot 6 — Communauté de partage

Tâches :
- Publication immédiate.
- Dépublication.
- Visibilité publique et non répertoriée.
- Pages publiques accessibles sans compte.
- Recherche des recettes publiques.
- Profils publics.
- Favoris communautaires.
- Commentaires et gestion de ses propres commentaires.
- Liens partageables et contrôle d'accès au lien.

Critères de sortie :
- Les visiteurs Web consultent les recettes publiques sans compte.
- Les actions communautaires nécessitent un compte vérifié.
- Les recettes privées ne sont jamais exposées.
- Les recettes non répertoriées sont exclues des résultats publics.
- Un lien d'une recette dépubliée ne révèle plus son contenu.

### Lot 7 — Administration et modération

Tâches :
- Tableau de bord administrateur.
- Gestion des utilisateurs.
- Désactivation/suppression des comptes.
- Retrait des recettes publiques.
- Modération des commentaires.
- Gestion des catégories et illustrations.
- Gestion des ingrédients et unités.
- Traçabilité des actions.

Critères de sortie :
- Les fonctions d'administration sont réservées aux administrateurs.
- Les opérations sensibles sont journalisées.
- La désactivation d'un référentiel ne casse pas les recettes existantes.

### Lot 8 — Android et hors connexion

Tâches :
- Stockage local des recettes personnelles.
- Stockage local des favoris.
- Mise à jour du cache en ligne.
- Consultation hors connexion.
- Mode cuisine hors connexion.
- Indication de la date de synchronisation.
- Gestion des données obsolètes et des erreurs.
- Stratégie de purge du cache.

Critères de sortie :
- Les recettes préalablement téléchargées sont consultables en mode avion.
- Aucune modification hors ligne n'est possible.
- Le retour en ligne déclenche l'actualisation du cache.
- Les données privées restent isolées par compte sur l'appareil.

### Lot 9 — Qualité, sécurité et mise en production

Tâches :
- Tests unitaires et intégration backend.
- Tests API.
- Tests Web end-to-end.
- Tests Android.
- Tests d'accès aux recettes privées et non répertoriées.
- Tests de suppression de compte.
- Tests PDF et hors connexion.
- Analyse de sécurité et dépendances.
- Optimisation des performances.
- Sauvegarde/restauration.
- Déploiement Web, backend et Android.
- Documentation d'exploitation.

Critères de sortie :
- Aucun défaut bloquant connu.
- Parcours critiques validés.
- Sauvegarde et restauration vérifiées.
- Procédure de déploiement documentée.
- Validation finale des responsables du produit.

## 5.4 Jalons de livraison

1. **Socle opérationnel** : lots 0 à 2.
2. **Carnet personnel utilisable** : lots 3 à 5.
3. **Version communautaire** : lots 6 et 7.
4. **Version Android hors connexion** : lot 8.
5. **Version officielle** : lot 9.

## 5.5 Dépendances et parallélisation

- Le lot 1 dépend de la validation des décisions structurantes du lot 0.
- Le lot 2 dépend du socle du lot 1.
- Les lots 3 et 4 dépendent du modèle utilisateur et des API du lot 2.
- Le lot 5 peut avancer en parallèle sur certains éléments UI dès que les contrats recette sont stables.
- Le lot 6 dépend des recettes et des profils.
- Le lot 7 peut commencer la conception pendant le lot 6, mais ses fonctions nécessitent les entités concernées.
- Le lot 8 doit être anticipé au lot 0 et réalisé après stabilisation des API de lecture.
- Le lot 9 est continu : tests et sécurité doivent être intégrés à chaque lot, même si la validation finale intervient à la fin.

## 5.6 Estimation

Aucune durée n'est fixée dans ce document. Une estimation réaliste nécessitera :
- le niveau de détail des maquettes ;
- le niveau de finition attendu ;
- le choix de l'hébergement et du stockage de fichiers ;
- le choix définitif de l'authentification ;
- les décisions restantes du dossier ;
- le niveau d'automatisation des tests et du déploiement.
