# GATHER

**L'espace de travail des associations étudiantes.** Application Android native (Java et XML) avec un serveur PHP/MySQL.

Un club étudiant perd souvent ses informations quand son bureau change. GATHER réunit les membres, les rôles, les comités, les événements,
les tâches, les annonces et la mémoire de l'association. L'application fonctionne sans réseau, puis se synchronise avec le serveur.

## Contenu de ce dossier

| Élément | Contenu |
|---|---|
| `GATHER-1.0.apk` | L'application, signée et installable (Android 8.0 ou plus récent) |
| `video/` | La démonstration et l'explication du code |
| `screenshots/` | Les captures d'écran, avec un index |
| `source/android/` | Le projet Android Studio complet |
| `source/backend/` | L'API PHP |
| `source/database/` | Le schéma (`schema.sql`), les données de démonstration (`seed.php`) et les migrations |
| `source/scripts/` | Installation, démarrage, arrêt et tests |
| `source/docs/` | Documentation technique, en anglais. Commencer par `RUBRIC.md` (barème) et `TECHNICAL.md` |

## Architecture

```
Écrans Java + layouts XML
        |  lecture et écriture
SQLite + file d'attente « sync_queue »
        |  SyncManager : JSON, HttpURLConnection
API PHP 8 (PDO, requêtes préparées)
        |
MySQL / MariaDB
```

| Partie | Technologies |
|---|---|
| Téléphone | Java 17, XML, `SQLiteOpenHelper`, `ListView` et adaptateurs personnalisés, `HttpURLConnection`, JSON, `LocationManager`, `AlarmManager`, Material Components |
| Serveur | PHP 8.2 avec PDO, MySQL/MariaDB (XAMPP) |

## Installation (Windows)

Le serveur est local : il faut l'installer pour utiliser l'application.

1. Installer [XAMPP 8.2](https://www.apachefriends.org) dans `C:\xampp` et [Android Studio](https://developer.android.com/studio).
   Dans le Device Manager, créer un émulateur nommé `gather` (Pixel 6, API 36).
2. Copier le **contenu** du dossier `source` dans `C:\DEVM\gather`.
   Pour un autre emplacement, changer les deux chemins de `scripts\apache-gather.conf`.
3. Ajouter cette ligne à la fin de `C:\xampp\apache\conf\httpd.conf` :
   `Include "C:/DEVM/gather/scripts/apache-gather.conf"`
4. Ouvrir PowerShell dans `C:\DEVM\gather` et démarrer le serveur et l'émulateur :
   `powershell -ExecutionPolicy Bypass -File scripts\start-gather.ps1 -Emulator`
   La première fois, un message indique que GATHER ne répond pas encore : c'est normal, la base n'existe pas.
5. Créer la base, le compte MySQL limité et les données de démonstration (une seule fois) :
   `powershell -ExecutionPolicy Bypass -File scripts\setup-database.ps1`
6. Installer l'application : glisser `GATHER-1.0.apk` sur la fenêtre de l'émulateur, puis ouvrir **GATHER**.
   Pour la compiler soi-même : Android Studio > Open > `C:\DEVM\gather\android`, puis Run.

Ensuite, `START-GATHER.cmd` démarre tout et `STOP-GATHER.cmd` arrête le serveur. Les données sont conservées.

Le mot de passe MySQL est généré au hasard sur chaque ordinateur, dans `backend\config.local.php`. Il n'est donc pas dans ce dossier ;
`backend\config.example.php` montre sa forme.

### Sur un vrai téléphone

L'application accepte le HTTP simple uniquement vers l'ordinateur local. Il faut donc passer par le câble USB :

1. Activer le débogage USB et brancher le téléphone.
2. Exécuter : `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:80`
3. Sur l'écran de connexion, toucher **Server address** et saisir `http://127.0.0.1:8080/gather/api/`

Cette procédure n'a pas été essayée sur un téléphone réel : tous les tests ont été faits sur l'émulateur.

## Comptes de démonstration

Mot de passe de tous les comptes : **Gather2026**

| E-mail | Ce que ce compte montre |
|---|---|
| `feriel@demo.gather.app` | Compte principal : responsable de comité, organise deux événements et participe à d'autres |
| `yosr@demo.gather.app` | Administratrice de IEEE ISG Student Branch |
| `yassine@demo.gather.app` | Responsable dans deux associations, simple membre dans deux autres |

Les noms des associations sont réels. Les rôles, événements, dates, résultats et annonces ont été **écrits pour la démonstration** :
ce ne sont pas des informations officielles. Les adresses e-mail n'existent pas.

## Vérifier rapidement

1. Se connecter avec `feriel@demo.gather.app`.
2. **Events** > IEEEXtreme 21 : le compte à rebours (Timer) et la préparation (ProgressBar).
3. Terminer une tâche de cet événement : la barre avance.
4. Activer le mode avion et terminer une autre tâche : l'application indique une modification en attente. Désactiver le mode avion : elle est envoyée.

Tests automatiques (émulateur démarré) : `powershell -ExecutionPolicy Bypass -File scripts\test-all.ps1`.
Ils utilisent une base séparée, `gather_test`, et désinstallent l'application à la fin.
