"""Plan of the demonstration video. One source for the captions, the script and the recording tool.

Each segment: id, title, points shown on the screen, narration (French), and either
  clip   = name of an emulator recording,   card = text slide,
  cues   = for a clip, the part of the recording (start, end) shown during each sentence,
  code   = list of (file, first line pattern, number of lines, [patterns to highlight]).
The code is read from the real project files when the video is built.
"""
J = 'android/app/src/main/java/com/gather/app/'
L = 'android/app/src/main/res/layout/'
B = 'backend/'

SEGMENTS = [
 dict(id='01', title='GATHER', card=['GATHER', "L'espace de travail des associations étudiantes", '',
      'Application Android native : Java et XML', 'SQLite sur le téléphone', 'PHP et MySQL sur le serveur'],
  points=[], narration="""Bonjour. Je vous présente GATHER, mon application Android pour les associations étudiantes.
Dans un club, les informations sont souvent dispersées entre plusieurs messageries, et elles disparaissent quand le bureau change.
GATHER rassemble au même endroit les membres, les événements, les tâches et la mémoire de l'association.
Je vais d'abord montrer l'application, puis expliquer le code."""),
 dict(id='02', title='Inscription et connexion', clip='auth',
  cues=[(0.5, 4), (4, 30.5), (30.5, 36), (36, 47), (47, 60), (60, 71), (71, 82)],
  points=['Contrôle des champs avant l\'envoi', 'Mot de passe haché sur le serveur', 'Message clair en cas d\'erreur'],
  narration="""Voici l'écran d'accueil. Je crée d'abord un compte.
Si l'adresse e-mail est incorrecte, le formulaire le signale et rien n'est envoyé.
Je corrige l'adresse, et le compte est créé : j'arrive directement dans l'application.
Je me déconnecte, puis je me connecte avec le compte de démonstration de Feriel.
Avec un mauvais mot de passe, le serveur refuse et l'application affiche un message simple.
Avec le bon mot de passe, la session s'ouvre, et elle reste ouverte même si je ferme l'application."""),
 dict(id='03', title='Tableau de bord et navigation', clip='nav',
  cues=[(0, 9), (9, 22.5), (22.5, 27), (27, 31), (33.5, 37), (37, 39.5)],
  points=['Cinq onglets', 'Menu pour les autres écrans', 'Interface en anglais et en français'],
  narration="""Le tableau de bord montre l'essentiel : le prochain événement, les invitations, mes tâches et les nouvelles.
En bas, cinq onglets : accueil, espaces, événements, tâches et profil.
Le menu donne accès au reste : découvrir des associations, rejoindre avec un code ou créer une association.
Dans les préférences, je choisis les notifications, le délai des rappels et la langue.
L'application existe en anglais et en français. Les données de démonstration, elles, sont en anglais."""),
 dict(id='04', title='Associations, membres et rôles', clip='orgs',
  cues=[(1, 8), (8, 10.3), (10, 10.4), (10.6, 20), (20.5, 26), (26, 28)],
  points=['Administrateur, responsable, membre', 'Le rôle dépend de l\'association', 'Recherche, filtres et tri'],
  narration="""Voici l'espace de la branche étudiante IEEE ISG, avec ses sections.
Dans la liste des membres, chaque personne a un rôle : administrateur, responsable de comité ou simple membre.
Le rôle appartient à l'association et non à la personne : on peut diriger un club et être simple membre d'un autre.
Je peux chercher un nom, filtrer la liste et changer le tri.
Les comités répartissent le travail entre de petites équipes. Feriel dirige le comité technique."""),
 dict(id='05', title='Événements : organiser ou participer', clip='events',
  cues=[(0.5, 5), (5, 11), (11, 18.5), (20, 27.5), (27.5, 31)],
  points=['Deux relations, deux tables', 'Deux filtres indépendants', 'Les boutons suivent les permissions'],
  narration="""La page des événements sépare ce que j'organise et ce à quoi je participe.
Chaque partie a son propre filtre : je peux voir les événements à venir en haut, et les événements passés en bas.
J'ouvre le Job Fair : Feriel y est inscrite comme participante, donc elle ne peut pas le modifier.
J'ouvre maintenant IEEEXtreme : elle l'organise, donc le bouton de modification apparaît.
Ce n'est pas seulement un bouton caché : le serveur vérifie aussi chaque permission."""),
 dict(id='06', title='Timer et ProgressBar', clip='timer',
  cues=[(5.5, 12.5), (12.6, 15.5), (15.5, 23), (23.8, 27), (27, 32), (32, 37), (37.5, 41), (43.5, 46.5)],
  points=['CountDownTimer : une mise à jour par seconde', 'ProgressBar : tâches finies / toutes les tâches'],
  narration="""Sur cet écran se trouvent les deux widgets spéciaux du barème.
Le premier est le Timer. Le compte à rebours est recalculé chaque seconde par un CountDownTimer.
Le second est la ProgressBar. Elle mesure la préparation réelle de l'événement : le nombre de tâches terminées divisé par le nombre total.
Je termine une tâche : la barre avance aussitôt. Je la décoche : la barre recule.
La valeur n'est donc pas décorative, elle vient de la base de données."""),
 dict(id='07', title='Tâches : filtres, tri et recherche', clip='tasks',
  cues=[(2, 6.5), (6.5, 20), (20, 24), (24, 46), (58.8, 61)],
  points=['Toutes, actuelles, en retard, terminées', 'Tri par échéance, priorité ou nom'],
  narration="""Voici mes tâches. Je peux les afficher toutes, ou seulement les tâches actuelles, en retard ou terminées.
Chaque tâche appartient à un seul de ces trois états.
Je peux aussi trier par échéance, par priorité ou par nom, et chercher un mot.
Dans le détail d'une tâche, on voit la personne responsable, l'échéance, la priorité et l'événement concerné."""),
 dict(id='08', title='Hors ligne et synchronisation', clip='offline',
  cues=[(1, 5), (5, 7.5), (7.5, 9), (9, 10.5), (10.5, 14), (14, 24)],
  points=['L\'action est enregistrée dans SQLite', 'Elle attend dans une file', 'Elle part au retour du réseau'],
  narration="""Je coupe maintenant le réseau avec le mode avion.
Je termine une tâche. L'application fonctionne toujours : le changement est enregistré dans SQLite, sur le téléphone.
Un bandeau indique honnêtement qu'une modification n'est pas encore envoyée.
L'écran de synchronisation montre l'action en attente.
Je rétablis le réseau : l'action part automatiquement, la file se vide, et le serveur contient la même donnée."""),
 dict(id='09', title='GPS et intents implicites', clip='gps',
  cues=[(11, 24), (24, 36.5), (38, 47), (53.5, 57.4), (72, 77.3)],
  points=['Distance jusqu\'à l\'événement', 'Itinéraire dans Maps', 'Partage avec une autre application'],
  narration="""L'organisateur peut enregistrer sa position actuelle comme lieu de l'événement.
Android demande d'abord l'autorisation, puis l'application trouve la position grâce au GPS.
Sur la page de l'événement, elle affiche la distance entre le téléphone et le lieu.
Le bouton Directions envoie un intent implicite : Android ouvre une application de cartes, ici Google Maps.
Le bouton Share fait la même chose pour un texte : c'est l'utilisateur qui choisit l'application."""),
 dict(id='10', title='Caméra, galerie et notifications', clip='media',
  cues=[(1, 7.5), (11, 20.5), (20.5, 23), (30, 35), (35, 38.5)],
  points=['Photo de profil : caméra ou galerie', 'Image stockée dans un fichier', 'Notification d\'une nouvelle annonce'],
  narration="""Dans le profil, je peux changer ma photo, depuis la galerie ou avec la caméra.
Je prends une photo : elle est recadrée en carré, enregistrée dans un fichier, puis envoyée au serveur.
Elle apparaît ensuite partout où mon nom apparaît.
Voici enfin une notification : une administratrice vient de publier une annonce, et Android me prévient.
Les rappels d'événements fonctionnent de la même façon, avec une alarme locale."""),
 dict(id='11', title="Mémoire de l'association et statistiques", clip='memory',
  cues=[(5, 8), (8, 15), (18.8, 23.5)],
  points=['L\'histoire reste quand l\'équipe change', 'Statistiques calculées depuis SQLite'],
  narration="""L'idée originale de GATHER est la mémoire de l'association.
Les événements réalisés, les décisions et les changements d'équipe y restent, même quand les responsables s'en vont.
L'écran des statistiques réutilise la ProgressBar pour la présence aux événements et le travail accompli."""),
 dict(id='12', title='Architecture', card=['Architecture', '', 'Écrans Java + XML', '↓ lisent et écrivent', 'SQLite + file « sync_queue »',
      '↓ SyncManager, JSON, HttpURLConnection', 'API PHP (PDO)', '↓', 'MySQL / MariaDB'],
  points=[], narration="""Passons au code. Les écrans Java lisent et écrivent uniquement dans SQLite. Ils n'attendent jamais le réseau.
Chaque action est aussi ajoutée à une file d'attente.
Le SyncManager envoie cette file en JSON à l'API PHP, puis récupère les données à jour.
Seul PHP connaît le mot de passe de la base MySQL : il n'est jamais dans l'application."""),
 dict(id='13', title='Activités et layouts XML', code=[
      (J + 'ui/HomeActivity.java', 'protected void onCreate', 18, ['screen(R.layout.activity_home', 'setOnItemSelectedListener']),
      (L + 'row_bar.xml', '<LinearLayout', 8, ['<ProgressBar'])],
  points=['Une Activity par écran', 'Les layouts sont en XML'],
  narration="""HomeActivity est l'activité principale. Dans onCreate, elle charge son layout XML et écoute la barre d'onglets.
Chaque onglet est un Fragment, c'est-à-dire une partie d'écran remplaçable.
Le second fichier est un layout XML réutilisable : un texte, un nombre et une ProgressBar.
Les listes utilisent une ListView et un adaptateur personnalisé, comme dans le cours."""),
 dict(id='14', title='Code du Timer', code=[
      (J + 'ui/Countdown.java', 'public void start', 23, ['new CountDownTimer', 'public void onTick', 'timer.cancel()']),
      (J + 'ui/HomeActivity.java', 'While the app is visible', 21, ['new Timer(', 'timer.schedule', 'timer.cancel()'])],
  points=['CountDownTimer : affichage', 'java.util.Timer : synchronisation', 'Arrêt dans onStop'],
  narration="""Le compte à rebours crée un CountDownTimer avec le temps restant et un intervalle de mille millisecondes.
À chaque seconde, onTick réécrit le texte. À zéro, onFinish met l'écran à jour.
Un second Timer, dans HomeActivity, lance une synchronisation toutes les soixante secondes.
Les deux sont arrêtés quand l'écran disparaît, pour ne pas consommer la batterie inutilement."""),
 dict(id='15', title='Code de la ProgressBar', code=[
      (J + 'data/Event.java', 'Event readiness', 2, ['readiness()']),
      (J + 'util/Rules.java', 'public static int percent', 3, ['percent']),
      (J + 'ui/Rows.java', 'A bar with its figures', 6, ['setProgress'])],
  points=['Pourcentage calculé', 'Puis setProgress'],
  narration="""La ProgressBar utilise trois petites méthodes.
Readiness divise les tâches terminées par le nombre total de tâches.
Percent évite la division par zéro.
Enfin, setProgress donne le résultat à la barre. La connexion et les listes utilisent aussi une ProgressBar de chargement."""),
 dict(id='16', title='SQLite et file d\'attente', code=[
      (J + 'data/GatherDb.java', 'public void onCreate', 11, ['CREATE TABLE " + t.getKey()', 'sync_queue']),
      (J + 'data/Actions.java', 'private void commit', 12, ['beginTransaction', 'localChange.accept', 'SyncQueue.add', 'setTransactionSuccessful'])],
  points=['SQLiteOpenHelper', 'Une transaction : tout ou rien'],
  narration="""GatherDb hérite de SQLiteOpenHelper. La méthode onCreate crée les tables, dont sync_queue, la file des actions à envoyer.
La méthode commit est le cœur du mode hors ligne.
Dans une seule transaction, elle modifie la table locale et ajoute l'action à la file.
Si l'une des deux échoue, rien n'est enregistré : l'écran et la file restent toujours cohérents."""),
 dict(id='17', title='Réseau et synchronisation', code=[
      (J + 'sync/ApiClient.java', 'public JSONObject post', 11, ['open("POST"', 'getOutputStream']),
      (J + 'sync/SyncManager.java', 'do { // if the user acts', 10, ['push(api', 'applySnapshot', 'Reminders.plan'])],
  points=['HttpURLConnection et JSON', '1. Envoyer  2. Recevoir'],
  narration="""ApiClient envoie du JSON avec HttpURLConnection, toujours dans un thread secondaire.
La synchronisation a deux étapes : push envoie la file dans l'ordre, puis applySnapshot remplace la copie locale par les données du serveur.
Si l'utilisateur agit pendant le téléchargement, la boucle recommence.
Après chaque synchronisation, les rappels sont aussi replanifiés."""),
 dict(id='18', title='API PHP', code=[
      (B + 'src/Operations.php', 'begin_write();', 16, ['processed_operations WHERE', '$handler($user', 'commit()']),
      (B + 'src/Access.php', 'Does this user', 7, ['role_permissions', "m.status = 'active'"]),
      (B + 'src/bootstrap.php', 'Runs a prepared statement', 7, ['prepare($sql)', 'execute($params)'])],
  points=['Chaque action n\'est exécutée qu\'une fois', 'Permission vérifiée sur le serveur', 'Requêtes préparées'],
  narration="""Côté serveur, chaque action a un identifiant unique. Si le téléphone l'envoie deux fois, elle n'est exécutée qu'une seule fois.
La classe Access vérifie le rôle de la personne dans cette association précise.
Toutes les requêtes SQL sont préparées avec PDO, ce qui protège contre les injections SQL.
Les mots de passe sont hachés avec password_hash et vérifiés avec password_verify."""),
 dict(id='19', title='Base de données MySQL', code=[
      ('database/schema.sql', 'CREATE TABLE memberships', 14, ['role_id VARCHAR', 'status ENUM']),
      ('database/schema.sql', 'CREATE TABLE event_organizers', 8, ['event_id CHAR', 'user_id CHAR'])],
  points=['23 tables', 'Organiser et participer : deux tables'],
  narration="""La base contient vingt-trois tables.
La table memberships relie une personne, une association et un rôle.
La table event_organizers indique qui organise un événement. Les inscriptions sont dans une autre table.
Chaque élément modifiable a aussi un numéro de version. Si deux personnes modifient le même élément, le serveur détecte le conflit et l'application demande quelle version garder."""),
 dict(id='20', title='Tests et conclusion', card=['Vérifications automatiques', '', '{php} contrôles du serveur', '{unit} tests unitaires', '{emu} tests sur l\'émulateur',
      '', 'Merci de votre attention'],
  points=[], narration="""Pour finir, le projet est vérifié par des tests automatiques : le serveur, les calculs, et l'application complète sur l'émulateur.
La principale limite est que le serveur est local. La prochaine étape serait un hébergement en HTTPS et des notifications push.
Merci de votre attention."""),
]

WORDS_PER_MINUTE = 135


def seconds(segment):
    """Estimated speaking time, plus two seconds to breathe."""
    return round(len(segment['narration'].split()) * 60 / WORDS_PER_MINUTE) + 2
