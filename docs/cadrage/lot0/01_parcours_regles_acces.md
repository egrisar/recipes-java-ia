# Lot 0 — Parcours utilisateurs, états et règles d'accès

## 1. Acteurs

- **Visiteur** : personne non connectée, Web uniquement.
- **Membre non vérifié** : compte créé, e-mail non vérifié.
- **Membre vérifié** : compte avec e-mail vérifié.
- **Administrateur** : rôle administrateur, avec les fonctions du lot 7.

## 2. États du compte

| État | Description | Transitions |
|---|---|---|
| Non vérifié | Inscrit, e-mail non confirmé | → Vérifié |
| Vérifié | Accès complet | → Désactivé (par administrateur), → Suppression en cours |
| Désactivé | Connexion refusée | → Vérifié (par administrateur) |
| Suppression en cours | Demande confirmée, traitement en cours | → Supprimé |
| Supprimé | Données personnelles effacées ou anonymisées | Terminal |

## 3. États d'une recette

La visibilité remplace la notion de « publication » : dépublier une recette revient à la passer en privée.

| Visibilité | Qui la voit | Recherche publique | Profil public | Commentaires | Lien |
|---|---|---|---|---|---|
| PRIVÉE | Propriétaire, administrateur (lecture pour modération uniquement si nécessaire) | Non | Non | Non | Non |
| NON RÉPERTORIÉE | Propriétaire, et membres vérifiés possédant le lien (F3) | Non | Non | Non | Oui, réservé aux connectés |
| PUBLIQUE | Tous, visiteurs compris (Web) | Oui | Oui | Oui (membres vérifiés) | Oui, sans compte |

## 4. Matrice d'accès

Légende : O = autorisé, N = refusé, P = autorisé au propriétaire uniquement.

| Action | Visiteur | Non vérifié | Vérifié | Admin |
|---|---|---|---|---|
| Voir une recette publique | O | O | O | O |
| Voir une recette non répertoriée | N | N | O (avec lien) | O |
| Voir une recette privée | N | P | P | N (sauf procédure de modération) |
| Créer, modifier, supprimer une recette | N | O (ses recettes) | O | N |
| Publier ou dépublier une recette | N | N | P | N |
| Rechercher des recettes publiques | O (F22 à confirmer) | O | O | O |
| Voir un profil public | O | O | O | O |
| Commenter une recette publique | N | N | O | N |
| Modifier ou supprimer son commentaire | N | N | O | N |
| Masquer un commentaire sur sa recette | N | N | O (propriétaire) | O |
| Ajouter ou retirer un favori | N | N | O (recette publique d'autrui) | N |
| Créer, modifier, supprimer sa note personnelle | N | O | O | N |
| Voir la note d'un autre utilisateur | N | N | N | N |
| Marquer ou démarquer une préférée | N | O (ses recettes) | O | N |
| Exporter une recette en PDF | N (recettes publiques seulement) | O (ses recettes) | O | N |
| Gérer les référentiels et utilisateurs | N | N | N | O |

Règles transverses :
- Une ressource privée d'un autre utilisateur répond **404** et non **403**, pour ne pas révéler son existence.
- Un identifiant de recette n'est jamais devinable : les liens utilisent des UUID.
- L'e-mail n'apparaît dans aucune réponse publique.

## 5. Parcours utilisateurs principaux

### P1 — Inscription et vérification
1. Saisie e-mail, mot de passe, pseudo.
2. Compte créé à l'état non vérifié, e-mail envoyé.
3. Clic sur le lien ou saisie du code (à choisir au lot 2).
4. Accès communautaire débloqué.
5. Renvoi possible de l'e-mail, avec limitation de débit.

### P2 — Créer une recette
1. Saisie du nom et des champs obligatoires.
2. Ajout des ingrédients : recherche dans le référentiel, création si absent (F1).
3. Ajout des étapes ordonnées.
4. Catégories et photo facultative.
5. Enregistrement en privée (visibilité par défaut).

### P3 — Publier une recette
1. Membre vérifié ouvre sa recette privée.
2. Choix « Rendre publique » avec confirmation explicite.
3. Recette visible dans la recherche et sur le profil, lien partageable généré.

### P4 — Dépublier
1. Propriétaire choisit « Passer en privée ».
2. Recherche et profil ne l'affichent plus, le lien public ne donne plus accès (404 pour les visiteurs).
3. Les favoris des autres membres sont supprimés (F20).

### P5 — Découvrir et mettre en favori
1. Visiteur ou membre recherche une recette publique.
2. Membre vérifié ajoute la recette à ses favoris.
3. La recette apparaît dans « Mes favoris », sans copie.

### P6 — Consulter en mode cuisine
1. Ouverture de la fiche, bouton « Mode cuisine ».
2. Étapes affichées une à une, écran maintenu allumé.
3. Sur Android, accès hors connexion aux recettes déjà synchronisées (lot 8).

### P7 — Commenter
1. Membre vérifié ouvre une recette publique.
2. Saisie et publication du commentaire.
3. Modification ou suppression par l'auteur du commentaire.
4. Signalement par un autre membre (F5), traité par administrateur.

### P8 — Supprimer son compte
1. Paramètres du compte, demande de suppression.
2. Réauthentification et confirmation explicite.
3. Traitement selon F4.
4. Déconnexion et purge du cache local Android.

### P9 — Modérer
1. Administrateur reçoit un signalement ou consulte la liste.
2. Retrait d'une recette publique, ou masquage ou suppression d'un commentaire.
3. Action journalisée (auteur, date, motif).

## 6. Règles de conservation des données

- Journal d'audit des actions sensibles de l'administrateur : conservation à définir avec le juridique.
- Données personnelles : suppression ou anonymisation à la demande de l'utilisateur.
- Aucune conservation de mot de passe en clair ; hachage adapté (Argon2 ou BCrypt).
