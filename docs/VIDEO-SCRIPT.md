# Script de la vidéo : GATHER

Démonstration et explication du code. Durée : **10:02** (maximum autorisé : 15:00).
Les temps correspondent à `submission/video/GATHER-demo-sans-narration.mp4`. Cette vidéo est **muette** : la voix doit être ajoutée (voir [le guide](VIDEO-RECORDING-GUIDE.md)).
Ce fichier est produit par `scripts/video/build.py` : pour changer un texte, modifier `scripts/video/segments.py`.

## Plan minuté

| # | Début | Fin | Sujet | À l'écran |
|---|---|---|---|---|
| 1 | 00:00 | 00:26 | GATHER | Diapositive |
| 2 | 00:26 | 01:13 | Inscription et connexion | Application : enregistrement « auth » |
| 3 | 01:13 | 01:49 | Tableau de bord et navigation | Application : enregistrement « nav » |
| 4 | 01:49 | 02:25 | Associations, membres et rôles | Application : enregistrement « orgs » |
| 5 | 02:25 | 03:03 | Événements : organiser ou participer | Application : enregistrement « events » |
| 6 | 03:03 | 03:40 | Timer et ProgressBar | Application : enregistrement « timer » |
| 7 | 03:40 | 04:11 | Tâches : filtres, tri et recherche | Application : enregistrement « tasks » |
| 8 | 04:11 | 04:41 | Hors ligne et synchronisation | Application : enregistrement « offline » |
| 9 | 04:41 | 05:15 | GPS et intents implicites | Application : enregistrement « gps » |
| 10 | 05:15 | 05:48 | Caméra, galerie et notifications | Application : enregistrement « media » |
| 11 | 05:48 | 06:08 | Mémoire de l'association et statistiques | Application : enregistrement « memory » |
| 12 | 06:08 | 06:36 | Architecture | Diapositive |
| 13 | 06:36 | 07:02 | Activités et layouts XML | Code source |
| 14 | 07:02 | 07:29 | Code du Timer | Code source |
| 15 | 07:29 | 07:50 | Code de la ProgressBar | Code source |
| 16 | 07:50 | 08:18 | SQLite et file d'attente | Code source |
| 17 | 08:18 | 08:43 | Réseau et synchronisation | Code source |
| 18 | 08:43 | 09:12 | API PHP | Code source |
| 19 | 09:12 | 09:40 | Base de données MySQL | Code source |
| 20 | 09:40 | 10:02 | Tests et conclusion | Diapositive |

# Narration

## 1. GATHER  (00:00 – 00:26)

Bonjour. Je vous présente GATHER, mon application Android pour les associations étudiantes.

Dans un club, les informations sont souvent dispersées entre plusieurs messageries, et elles disparaissent quand le bureau change.

GATHER rassemble au même endroit les membres, les événements, les tâches et la mémoire de l'association.

Je vais d'abord montrer l'application, puis expliquer le code.

## 2. Inscription et connexion  (00:26 – 01:13)

Voici l'écran d'accueil. Je crée d'abord un compte.

Si l'adresse e-mail est incorrecte, le formulaire le signale et rien n'est envoyé.

Je corrige l'adresse, et le compte est créé : j'arrive directement dans l'application.

Je me déconnecte, puis je me connecte avec le compte de démonstration de Feriel.

Avec un mauvais mot de passe, le serveur refuse et l'application affiche un message simple.

Avec le bon mot de passe, la session s'ouvre, et elle reste ouverte même si je ferme l'application.

## 3. Tableau de bord et navigation  (01:13 – 01:49)

Le tableau de bord montre l'essentiel : le prochain événement, les invitations, mes tâches et les nouvelles.

En bas, cinq onglets : accueil, espaces, événements, tâches et profil.

Le menu donne accès au reste : découvrir des associations, rejoindre avec un code ou créer une association.

Dans les préférences, je choisis les notifications, le délai des rappels et la langue.

L'application existe en anglais et en français. Les données de démonstration, elles, sont en anglais.

## 4. Associations, membres et rôles  (01:49 – 02:25)

Voici l'espace de la branche étudiante IEEE ISG, avec ses sections.

Dans la liste des membres, chaque personne a un rôle : administrateur, responsable de comité ou simple membre.

Le rôle appartient à l'association et non à la personne : on peut diriger un club et être simple membre d'un autre.

Je peux chercher un nom, filtrer la liste et changer le tri.

Les comités répartissent le travail entre de petites équipes. Feriel dirige le comité technique.

## 5. Événements : organiser ou participer  (02:25 – 03:03)

La page des événements sépare ce que j'organise et ce à quoi je participe.

Chaque partie a son propre filtre : je peux voir les événements à venir en haut, et les événements passés en bas.

J'ouvre le Job Fair : Feriel y est inscrite comme participante, donc elle ne peut pas le modifier.

J'ouvre maintenant IEEEXtreme : elle l'organise, donc le bouton de modification apparaît.

Ce n'est pas seulement un bouton caché : le serveur vérifie aussi chaque permission.

## 6. Timer et ProgressBar  (03:03 – 03:40)

Sur cet écran se trouvent les deux widgets spéciaux du barème.

Le premier est le Timer. Le compte à rebours est recalculé chaque seconde par un CountDownTimer.

Le second est la ProgressBar. Elle mesure la préparation réelle de l'événement : le nombre de tâches terminées divisé par le nombre total.

Je termine une tâche : la barre avance aussitôt. Je la décoche : la barre recule.

La valeur n'est donc pas décorative, elle vient de la base de données.

## 7. Tâches : filtres, tri et recherche  (03:40 – 04:11)

Voici mes tâches. Je peux les afficher toutes, ou seulement les tâches actuelles, en retard ou terminées.

Chaque tâche appartient à un seul de ces trois états.

Je peux aussi trier par échéance, par priorité ou par nom, et chercher un mot.

Dans le détail d'une tâche, on voit la personne responsable, l'échéance, la priorité et l'événement concerné.

## 8. Hors ligne et synchronisation  (04:11 – 04:41)

Je coupe maintenant le réseau avec le mode avion.

Je termine une tâche. L'application fonctionne toujours : le changement est enregistré dans SQLite, sur le téléphone.

Un bandeau indique honnêtement qu'une modification n'est pas encore envoyée.

L'écran de synchronisation montre l'action en attente.

Je rétablis le réseau : l'action part automatiquement, la file se vide, et le serveur contient la même donnée.

## 9. GPS et intents implicites  (04:41 – 05:15)

L'organisateur peut enregistrer sa position actuelle comme lieu de l'événement.

Android demande d'abord l'autorisation, puis l'application trouve la position grâce au GPS.

Sur la page de l'événement, elle affiche la distance entre le téléphone et le lieu.

Le bouton Directions envoie un intent implicite : Android ouvre une application de cartes, ici Google Maps.

Le bouton Share fait la même chose pour un texte : c'est l'utilisateur qui choisit l'application.

## 10. Caméra, galerie et notifications  (05:15 – 05:48)

Dans le profil, je peux changer ma photo, depuis la galerie ou avec la caméra.

Je prends une photo : elle est recadrée en carré, enregistrée dans un fichier, puis envoyée au serveur.

Elle apparaît ensuite partout où mon nom apparaît.

Voici enfin une notification : une administratrice vient de publier une annonce, et Android me prévient.

Les rappels d'événements fonctionnent de la même façon, avec une alarme locale.

## 11. Mémoire de l'association et statistiques  (05:48 – 06:08)

L'idée originale de GATHER est la mémoire de l'association.

Les événements réalisés, les décisions et les changements d'équipe y restent, même quand les responsables s'en vont.

L'écran des statistiques réutilise la ProgressBar pour la présence aux événements et le travail accompli.

## 12. Architecture  (06:08 – 06:36)

Passons au code. Les écrans Java lisent et écrivent uniquement dans SQLite. Ils n'attendent jamais le réseau.

Chaque action est aussi ajoutée à une file d'attente.

Le SyncManager envoie cette file en JSON à l'API PHP, puis récupère les données à jour.

Seul PHP connaît le mot de passe de la base MySQL : il n'est jamais dans l'application.

## 13. Activités et layouts XML  (06:36 – 07:02)

À l'écran : `android/app/src/main/java/com/gather/app/ui/HomeActivity.java`, lignes 36 à 53.

À l'écran : `android/app/src/main/res/layout/row_bar.xml`, lignes 2 à 8.

HomeActivity est l'activité principale. Dans onCreate, elle charge son layout XML et écoute la barre d'onglets.

Chaque onglet est un Fragment, c'est-à-dire une partie d'écran remplaçable.

Le second fichier est un layout XML réutilisable : un texte, un nombre et une ProgressBar.

Les listes utilisent une ListView et un adaptateur personnalisé, comme dans le cours.

## 14. Code du Timer  (07:02 – 07:29)

À l'écran : `android/app/src/main/java/com/gather/app/ui/Countdown.java`, lignes 16 à 38.

À l'écran : `android/app/src/main/java/com/gather/app/ui/HomeActivity.java`, lignes 93 à 113.

Le compte à rebours crée un CountDownTimer avec le temps restant et un intervalle de mille millisecondes.

À chaque seconde, onTick réécrit le texte. À zéro, onFinish met l'écran à jour.

Un second Timer, dans HomeActivity, lance une synchronisation toutes les soixante secondes.

Les deux sont arrêtés quand l'écran disparaît, pour ne pas consommer la batterie inutilement.

## 15. Code de la ProgressBar  (07:29 – 07:50)

À l'écran : `android/app/src/main/java/com/gather/app/data/Event.java`, lignes 48 à 49.

À l'écran : `android/app/src/main/java/com/gather/app/util/Rules.java`, lignes 21 à 23.

À l'écran : `android/app/src/main/java/com/gather/app/ui/Rows.java`, lignes 183 à 188.

La ProgressBar utilise trois petites méthodes.

Readiness divise les tâches terminées par le nombre total de tâches.

Percent évite la division par zéro.

Enfin, setProgress donne le résultat à la barre. La connexion et les listes utilisent aussi une ProgressBar de chargement.

## 16. SQLite et file d'attente  (07:50 – 08:18)

À l'écran : `android/app/src/main/java/com/gather/app/data/GatherDb.java`, lignes 112 à 122.

À l'écran : `android/app/src/main/java/com/gather/app/data/Actions.java`, lignes 32 à 43.

GatherDb hérite de SQLiteOpenHelper. La méthode onCreate crée les tables, dont sync_queue, la file des actions à envoyer.

La méthode commit est le cœur du mode hors ligne.

Dans une seule transaction, elle modifie la table locale et ajoute l'action à la file.

Si l'une des deux échoue, rien n'est enregistré : l'écran et la file restent toujours cohérents.

## 17. Réseau et synchronisation  (08:18 – 08:43)

À l'écran : `android/app/src/main/java/com/gather/app/sync/ApiClient.java`, lignes 39 à 49.

À l'écran : `android/app/src/main/java/com/gather/app/sync/SyncManager.java`, lignes 137 à 146.

ApiClient envoie du JSON avec HttpURLConnection, toujours dans un thread secondaire.

La synchronisation a deux étapes : push envoie la file dans l'ordre, puis applySnapshot remplace la copie locale par les données du serveur.

Si l'utilisateur agit pendant le téléchargement, la boucle recommence.

Après chaque synchronisation, les rappels sont aussi replanifiés.

## 18. API PHP  (08:43 – 09:12)

À l'écran : `backend/src/Operations.php`, lignes 60 à 75.

À l'écran : `backend/src/Access.php`, lignes 18 à 24.

À l'écran : `backend/src/bootstrap.php`, lignes 68 à 74.

Côté serveur, chaque action a un identifiant unique. Si le téléphone l'envoie deux fois, elle n'est exécutée qu'une seule fois.

La classe Access vérifie le rôle de la personne dans cette association précise.

Toutes les requêtes SQL sont préparées avec PDO, ce qui protège contre les injections SQL.

Les mots de passe sont hachés avec password_hash et vérifiés avec password_verify.

## 19. Base de données MySQL  (09:12 – 09:40)

À l'écran : `database/schema.sql`, lignes 79 à 92.

À l'écran : `database/schema.sql`, lignes 156 à 163.

La base contient vingt-trois tables.

La table memberships relie une personne, une association et un rôle.

La table event_organizers indique qui organise un événement. Les inscriptions sont dans une autre table.

Chaque élément modifiable a aussi un numéro de version. Si deux personnes modifient le même élément, le serveur détecte le conflit et l'application demande quelle version garder.

## 20. Tests et conclusion  (09:40 – 10:02)

Pour finir, le projet est vérifié par des tests automatiques : le serveur, les calculs, et l'application complète sur l'émulateur.

La principale limite est que le serveur est local. La prochaine étape serait un hébergement en HTTPS et des notifications push.

Merci de votre attention.
