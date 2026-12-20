# Formulaire de remise : textes prêts à copier

## Titre du projet

> **GATHER : application Android de gestion collaborative des associations étudiantes**

## Type d'application

> **Application mobile native Android** (Java et XML), avec stockage local SQLite et serveur PHP/MySQL.

Si le formulaire propose « native », « hybride » ou « web », choisir **native**. Les écrans sont écrits en Java et XML avec le SDK Android :
il n'y a ni page web intégrée, ni Flutter, ni React Native. Le serveur PHP/MySQL ne change pas ce type : il fournit seulement les données.

## Description courte

> GATHER est une application Android native qui réunit au même endroit les membres, les événements, les tâches et la mémoire des associations étudiantes. Elle fonctionne sans réseau et se synchronise avec un serveur PHP/MySQL.

## Description complète

> Dans une association étudiante, les informations sont dispersées entre plusieurs messageries et se perdent quand le bureau change. GATHER propose un espace de travail unique : un seul compte permet d'appartenir à plusieurs associations, avec un rôle différent dans chacune (administrateur, responsable de comité ou membre).
>
> L'application permet de s'inscrire et de se connecter, de découvrir une association et de la rejoindre, de gérer ses membres et ses comités, d'organiser des événements, de s'y inscrire et de noter les présences, de répartir les tâches et de publier des annonces. La « mémoire de l'association » conserve les projets, les décisions et les équipes successives.
>
> Un compte à rebours (Timer) indique le temps restant avant chaque événement et des barres de progression (ProgressBar) montrent l'avancement réel de sa préparation. Les listes peuvent être recherchées, filtrées et triées. L'application utilise aussi le GPS pour afficher la distance jusqu'à un événement, des intents implicites pour l'itinéraire, le partage et les liens externes, la caméra et la galerie pour les photos, et des notifications locales pour les nouveautés et les rappels.
>
> Sur le plan technique, l'application est développée en Java et XML. Toutes les données sont lues et écrites dans SQLite : l'utilisateur peut donc travailler hors ligne. Chaque modification est placée dans une file d'attente, puis envoyée en JSON à une API PHP (PDO, requêtes préparées) reliée à une base MySQL. Le serveur vérifie chaque permission, n'exécute jamais deux fois la même action et détecte les conflits entre deux utilisateurs. Les mots de passe sont hachés. L'interface est disponible en anglais et en français.

## Technologies (si un champ les demande)

> Java 17, XML, Android SDK 36 (Android 8.0 minimum), SQLite, HttpURLConnection, JSON, PHP 8.2, PDO, MySQL/MariaDB, XAMPP, Material Components

## Les 15 captures

Dossier : `submission/screenshots/`

| Fichier | Ce qu'on voit | Critère du barème |
|---|---|---|
| `01-connexion.png` | Connexion. Un mauvais mot de passe est refusé par le serveur avec un message simple. | Page de connexion (5 pts avec la capture 02) |
| `02-inscription.png` | Inscription. Les champs sont contrôlés avant l'envoi : ici, une adresse e-mail incorrecte. | Page d'inscription |
| `03-tableau-de-bord.png` | Tableau de bord de Feriel : prochain événement avec compte à rebours, invitation, tâches. | Interfaces, navigation, Timer |
| `04-liste-associations.png` | Associations de Feriel, avec son rôle dans chacune, la recherche et les filtres. | Fonctionnalités de base, données filtrées |
| `05-espace-association.png` | Espace de la branche IEEE ISG et ses sections. | Interfaces, fonctionnalités de base |
| `06-membres-et-roles.png` | Membres d'une association : administratrice, responsables de comité et membres. | Rôles et privilèges |
| `07-comites.png` | Comités, avec leur responsable et leurs tâches restantes. | Fonctionnalités de base |
| `08-evenements-organises-et-suivis.png` | Événements organisés et événements suivis, chacun avec son propre filtre. | Données filtrées, ProgressBar |
| `09-evenement-timer-et-progressbar.png` | Un événement : compte à rebours en direct (Timer) et préparation à 29 % (ProgressBar). Le crayon indique que Feriel peut le modifier. | Timer (10 pts), ProgressBar (10 pts) |
| `10-taches-et-filtres.png` | Tâches de Feriel : toutes, actuelles, en retard ou terminées, avec recherche et tri. | Données triées et filtrées |
| `11-profil-et-photo.png` | Profil, avec une photo prise dans l'application (caméra virtuelle de l'émulateur). | Profil, bonus multimédia |
| `12-memoire-association.png` | Mémoire de l'association : événements, projets et décisions dans l'ordre. | Fonctionnalités de base |
| `13-notification.png` | Notification Android reçue après la publication d'une annonce par une administratrice. | Bonus notifications |
| `14-gps-et-itineraire.png` | Le bouton Directions ouvre le lieu de l'événement dans Google Maps, à partir de ses coordonnées GPS. | Bonus GPS et intents implicites |
| `15-hors-ligne-et-synchronisation.png` | Mode avion : une tâche terminée hors ligne est gardée et sera envoyée plus tard. | SQLite, synchronisation |

## Dossier partagé (Google Drive, OneDrive...)

- [ ] Vérifier que `submission\video` contient la vidéo **avec ta voix** (`GATHER-demo.mp4`), et plus la version muette.
- [ ] Envoyer **tout le dossier** `C:\DEVM\gather\submission`, et seulement lui. Ne jamais envoyer `C:\DEVM\gather` en entier : il contient des mots de passe locaux.
- [ ] Renommer le dossier en ligne avec ton nom, si le professeur le demande.
- [ ] Partage : « Tous les utilisateurs disposant du lien », rôle **Lecteur**.
- [ ] Ouvrir le lien dans une fenêtre privée, sans être connectée à ton compte : le dossier doit s'ouvrir.
- [ ] Vérifier qu'on peut y voir `README.md`, `GATHER-1.0.apk`, `source`, `screenshots` et `video`.
- [ ] Lien du dossier : `______________________________`

## Lien de la vidéo

- [ ] La vidéo dure moins de 15 minutes et on entend bien la voix.
- [ ] Elle est envoyée dans le dossier partagé, ou sur YouTube en « Non répertoriée ».
- [ ] Attendre la fin du traitement en ligne, puis vérifier que la lecture fonctionne en haute qualité.
- [ ] Ouvrir le lien dans une fenêtre privée.
- [ ] Lien de la vidéo : `______________________________`
- [ ] Laisser les liens actifs jusqu'à la publication des notes.
