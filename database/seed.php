<?php
/**
 * DEMO DATA - eight people and six student organizations of ISG Tunis, for the presentation.
 * The names of the people and organizations were given by the project owner. Everything else (biographies, roles,
 * events, dates, tasks, announcements, history) was WRITTEN FOR THE DEMO and is not official information.
 *
 * Command line only:  C:\xampp\php\php.exe database\seed.php
 *   Does nothing if the database already contains accounts.
 *   --replace-old-demo : first removes the previous fictional demo (Amira, Carthage Tech Club...), and only that.
 *                        Everything happens in one transaction: if anything fails, nothing has changed.
 * Dates are calculated from today, so the demo always has past and upcoming events.
 */
declare(strict_types=1);
if (PHP_SAPI !== 'cli') {
    exit;
}
require __DIR__ . '/../backend/src/bootstrap.php';
require __DIR__ . '/../backend/src/Operations.php';
set_exception_handler(function (Throwable $e): void {
    fwrite(STDERR, $e . PHP_EOL . "Nothing was changed.\n");
    exit(1);
});

const DAY = 86400;
const ISG = 'Institut Supérieur de Gestion de Tunis (ISG Tunis)';
const NOTE = "\n\n(Demo profile written for GATHER. It is not an official text of the organization.)";
const CAMPUS = [36.8045, 10.1513]; // ISG Tunis on OpenStreetMap

db()->beginTransaction();
if (in_array('--replace-old-demo', $argv, true)) {
    remove_old_demo();
}
if ((int) value('SELECT COUNT(*) FROM users') > 0) {
    db()->rollBack();
    echo "Accounts already exist: demo data not added.\n";
    exit(0);
}

/** Exact names of the first demo. An account or organization created by somebody else is never touched. */
function remove_old_demo(): void
{
    $orgs = ['Carthage Tech Club', 'Green Campus', 'Atelier Culturel', 'Debate Circle', 'Night Sky Society', 'Startup Table'];
    $people = ['amira' => 'Amira Haddad', 'yassine' => 'Yassine Trabelsi', 'salma' => 'Salma Gharbi', 'karim' => 'Karim Mansour',
        'ines' => 'Ines Bouzid', 'omar' => 'Omar Jaziri', 'nour' => 'Nour Chebbi', 'lina' => 'Lina Ferchichi'];
    foreach ($orgs as $name) {
        q("DELETE FROM organizations WHERE name = ? AND description LIKE '%(Demo organization)'", [$name]);
    }
    foreach ($people as $key => $name) {
        q('DELETE FROM users WHERE email = ? AND full_name = ?', ["$key@demo.gather.app", $name]);
    }
}

$now = time();
$today = strtotime('today');
/** Timestamp of "in $days days at $hour o'clock". */
$at = fn(int $days, float $hour = 12): int => (int) ($today + $days * DAY + $hour * 3600);
/** Same day, moved to the Monday when it falls on a Sunday. */
$open = fn(int $days): int => date('w', $today + $days * DAY) === '0' ? $days + 1 : $days;
$add = [Operations::class, 'insert'];

// ---- People (same demo password for all, documented in the README) -------------
$hash = password_hash('Gather2026', PASSWORD_DEFAULT);
$people = [
    'feriel' => ['Feriel Bououazizi', 'Business computing student. I like turning a messy idea into an event that starts on time.'],
    'yosr' => ['Yosr Ferjani', 'I coordinate, I listen, and I keep the meeting under an hour.'],
    'syrine' => ['Syrine Guermazi', 'Interested in projects that earn money and solve a real problem.'],
    'chahrazed' => ['Chahrazed Ouesleti', 'Trying to leave the campus a little greener than I found it.'],
    'eya' => ['Eya Jandoubi', 'Explaining something is the best way to understand it.'],
    'salma' => ['Salma Ben Hamza', 'Marketing student. I connect students with the companies that need them.'],
    'mohamed' => ['Mohamed Cherif', 'Networks, security, and a lot of patience for capture-the-flag puzzles.'],
    'yassine' => ['Yassine Askri', 'Finance by day, Python scripts by night.'],
];
$id = [];
foreach ($people as $key => [$name, $bio]) {
    $id[$key] = uuid();
    $add('users', ['id' => $id[$key], 'full_name' => $name, 'email' => "$key@demo.gather.app", 'password_hash' => $hash,
        'university' => ISG, 'bio' => $bio, 'created_at' => $at(-520)]);
    $add('user_preferences', ['user_id' => $id[$key]]);
}

// ---- Organizations: name, tagline, category, visibility, code, administrator, day on GATHER, description -------
$orgs = [
    'ieee' => ['IEEE ISG Student Branch', 'Technology, shared between students.', 'tech', 'public', 'IEEE2026', 'yosr', -480,
        'A student branch for people who enjoy technology: technical sessions, programming contests and meetings with other IEEE members. Every level is welcome.'],
    'enactus' => ['ENACTUS ISG', 'Entrepreneurship with a social purpose.', 'social', 'public', 'ENAC2026', 'syrine', -460,
        'Students who design small businesses that answer a social or environmental need, from the first interview to the first customer.'],
    'sma' => ['SMA Junior Entreprise', 'Students at work for real clients.', 'business', 'hybrid', 'SMAJ2026', 'salma', -470,
        'SMA JE is a junior enterprise: students carry out assignments for companies and prepare their own entry into professional life.'],
    'securinets' => ['SECURINETS ISG', 'Learn security by practising it.', 'tech', 'hybrid', 'SECU2026', 'mohamed', -440,
        'A club about information security: good habits for everybody, and hands-on challenges for those who want to go further.'],
    'fahmologia' => ['FAHMOLOGIA ISG', 'Understand first, memorise later.', 'education', 'public', 'FAHM2026', 'eya', -400,
        'Students who explain difficult subjects to each other, in plain words and small groups.'],
    'zero' => ['3ZERO ISG', 'Zero exclusion, zero carbon, zero poverty.', 'social', 'public', 'ZERO2026', 'chahrazed', -380,
        'A club for concrete, local actions on inclusion, the environment and solidarity, starting with the campus itself.'],
];
foreach ($orgs as $key => [$name, $tagline, $category, $visibility, $code, $founder, $day, $description]) {
    $id[$key] = uuid();
    $add('organizations', ['id' => $id[$key], 'name' => $name, 'tagline' => $tagline, 'description' => $description . NOTE,
        'category' => $category, 'university' => ISG, 'visibility' => $visibility, 'invite_code' => $code,
        'created_by' => $id[$founder], 'created_at' => $at($day)]);
}

// Feriel belongs to IEEE only: she attends the Job Fair as a guest, because that event is open to every student.
$memberships = [
    ['ieee', 'yosr', 'admin', 'active', -480], ['ieee', 'feriel', 'leader', 'active', -430], ['ieee', 'eya', 'leader', 'active', -410],
    ['ieee', 'mohamed', 'member', 'active', -400], ['ieee', 'yassine', 'member', 'active', -300],
    ['ieee', 'chahrazed', 'member', 'active', -90], ['ieee', 'salma', 'member', 'pending', -1],
    ['enactus', 'syrine', 'admin', 'active', -460], ['enactus', 'chahrazed', 'leader', 'active', -420],
    ['enactus', 'salma', 'member', 'active', -350], ['enactus', 'yassine', 'member', 'active', -70],
    ['sma', 'salma', 'admin', 'active', -470], ['sma', 'yassine', 'leader', 'active', -390], ['sma', 'syrine', 'leader', 'active', -360],
    ['sma', 'eya', 'member', 'active', -120], ['sma', 'mohamed', 'member', 'left', -380],
    ['securinets', 'mohamed', 'admin', 'active', -440], ['securinets', 'yassine', 'leader', 'active', -330],
    ['securinets', 'yosr', 'member', 'active', -310], ['securinets', 'chahrazed', 'member', 'invited', -3],
    ['fahmologia', 'eya', 'admin', 'active', -400], ['fahmologia', 'salma', 'leader', 'active', -340],
    ['fahmologia', 'syrine', 'member', 'active', -200], ['fahmologia', 'mohamed', 'member', 'active', -90],
    ['zero', 'chahrazed', 'admin', 'active', -380], ['zero', 'yosr', 'leader', 'active', -320],
    ['zero', 'syrine', 'member', 'active', -220], ['zero', 'eya', 'member', 'active', -96], ['zero', 'feriel', 'member', 'invited', -2],
];
foreach ($memberships as [$org, $who, $role, $status, $day]) {
    $add('memberships', ['id' => uuid(), 'org_id' => $id[$org], 'user_id' => $id[$who], 'role_id' => $role, 'status' => $status,
        'joined_at' => in_array($status, ['active', 'left'], true) ? $at($day) : null, 'created_at' => $at($day)]);
}

$committees = [
    'technical' => ['ieee', 'Technical activities', 'Contests, technical sessions and everything that needs a computer lab.', 'feriel', ['mohamed', 'yassine'], -400],
    'comm' => ['ieee', 'Communication', 'Posters, photos and the voice of the branch.', 'eya', ['chahrazed'], -390],
    'projects' => ['enactus', 'Projects', 'Follows each student project from the idea to the first customer.', 'chahrazed', ['yassine', 'salma'], -400],
    'companies' => ['sma', 'Company relations', 'First contact with companies, and follow-up after each meeting.', 'yassine', ['eya'], -370],
    'quality' => ['sma', 'Quality', 'Reviews every assignment before it reaches the client.', 'syrine', [], -350],
    'training' => ['securinets', 'Training', 'Prepares the workshops and the practice challenges.', 'yassine', ['yosr'], -320],
    'content' => ['fahmologia', 'Content', 'Chooses the subjects and writes the one-page summaries.', 'salma', ['syrine', 'mohamed'], -330],
    'campus' => ['zero', 'Campus actions', 'Sorting, repairing and reusing, on campus.', 'yosr', ['syrine', 'eya'], -310],
];
foreach ($committees as $key => [$org, $name, $description, $leader, $members, $day]) {
    $id[$key] = uuid();
    $add('committees', ['id' => $id[$key], 'org_id' => $id[$org], 'name' => $name, 'description' => $description,
        'leader_id' => $id[$leader], 'created_at' => $at($day)]);
    foreach ([$leader, ...$members] as $who) {
        q('INSERT INTO committee_members VALUES (?,?)', [$id[$key], $id[$who]]);
    }
}

// ---- Events: org, title, place, first day, hour, length in hours, capacity, open to all, ORGANIZERS, REGISTERED, came, text ---
// The organizers and the people who registered are two separate lists, stored in two separate tables.
$events = [
    'xtreme' => ['ieee', 'IEEEXtreme 21', 'Computer labs, ISG Tunis', 21, 1, 24, 45, 0, ['feriel', 'yosr'], ['mohamed', 'yassine', 'chahrazed', 'eya'], null,
        'Twenty-four hours of programming in teams of three. The labs stay open all night, with coffee, a quiet room and someone to help if a computer gives up.'],
    'ieeeday' => ['ieee', 'IEEE Day', 'Main hall, ISG Tunis', -74, 14, 4, 80, 1, ['feriel', 'eya'], ['yosr', 'mohamed', 'yassine', 'chahrazed', 'salma'], ['yosr', 'mohamed', 'yassine', 'salma'],
        'An afternoon to discover the branch: short talks, two demonstrations and a table to meet the members.'],
    'edweek' => ['ieee', 'IEEE Education Week', 'Room 12, ISG Tunis', -250, 9, 104, 60, 0, ['yosr', 'mohamed'], ['feriel', 'yassine', 'eya'], ['feriel', 'yassine'],
        'Five mornings about learning: online courses, study methods and an open session for questions.'],
    'git' => ['ieee', 'Git and GitHub for beginners', 'Computer lab 2, ISG Tunis', 9, 14, 3, 24, 0, ['mohamed'], ['yassine', 'chahrazed'], null,
        'From the first commit to a shared project. Bring your laptop.'],
    'fair' => ['sma', 'SMA JE Job Fair', 'Main hall, ISG Tunis', 32, 9, 8, 200, 1, ['salma', 'yassine'], ['feriel', 'eya', 'syrine', 'chahrazed'], null,
        'One day to meet recruiters, have a CV read by a professional and practise an interview. Open to every student.'],
    'cv' => ['sma', 'CV and interview clinic', 'Room 8, ISG Tunis', -28, 15, 3, 30, 1, ['syrine'], ['eya', 'yassine', 'mohamed'], ['eya', 'yassine'],
        'Ten minutes per person: one page read aloud, three things to improve.'],
    'pitch' => ['enactus', 'Social impact pitch night', 'Amphitheatre A, ISG Tunis', 17, 17, 3, 100, 1, ['syrine', 'chahrazed'], ['salma', 'yassine'], null,
        'Each team has five minutes to present its project, then the audience asks the difficult questions.'],
    'kickoff' => ['enactus', 'Project kick-off day', 'Room 5, ISG Tunis', -45, 10, 5, 40, 0, ['chahrazed'], ['syrine', 'salma', 'yassine'], ['syrine', 'salma'],
        'Teams are formed, needs are listed, and everybody leaves with a first task.'],
    'ctf' => ['securinets', 'Capture the flag: beginner edition', 'Computer lab 1, ISG Tunis', 11, 13, 5, 36, 1, ['mohamed', 'yassine'], ['yosr'], null,
        'Small security puzzles, solved in pairs on machines prepared for it. No experience needed.'],
    'password' => ['securinets', 'Passwords that really protect you', 'Room 3, ISG Tunis', -36, 16, 2, 50, 0, ['yassine'], ['mohamed', 'yosr'], ['mohamed', 'yosr'],
        'Why long sentences beat complicated words, and how to use a password manager.'],
    'stats' => ['fahmologia', 'Statistics made simple', 'Library, ISG Tunis', 6, 15, 2, 25, 0, ['salma'], ['syrine', 'mohamed', 'eya'], null,
        'Mean, variance and confidence intervals explained with examples from daily life, before the exams.'],
    'study' => ['fahmologia', 'Study skills evening', 'Library, ISG Tunis', -52, 17, 2, 25, 1, ['eya'], ['salma', 'syrine', 'mohamed'], ['salma', 'syrine', 'mohamed'],
        'Planning a week, taking notes that can be read again, and stopping on time.'],
    'waste' => ['zero', 'Zero waste day on campus', 'Courtyard, ISG Tunis', 19, 10, 5, null, 1, ['chahrazed', 'yosr'], ['syrine', 'eya'], null,
        'Sorting points, a swap table for books, and a count of what the campus throws away in one day.'],
    'repair' => ['zero', 'Repair café', 'Courtyard, ISG Tunis', -24, 14, 3, 40, 0, ['yosr'], ['chahrazed', 'syrine', 'eya'], ['chahrazed', 'eya'],
        'Bring a lamp, a bag or a charger that no longer works, and repair it with someone who knows how.'],
];
foreach ($events as $key => &$e) {
    [$org, $title, $place, $day, $hour, $hours, $capacity, $all, $organizers, $registered, $came, $text] = $e;
    $day = $e[3] = in_array($key, ['xtreme', 'edweek'], true) ? $day : $open($day);
    $id[$key] = uuid();
    $add('events', ['id' => $id[$key], 'org_id' => $id[$org], 'title' => $title, 'description' => $text, 'location' => $place,
        'latitude' => CAMPUS[0], 'longitude' => CAMPUS[1], 'starts_at' => $at($day, $hour), 'ends_at' => $at($day, $hour + $hours),
        'capacity' => $capacity, 'open_to_all' => $all, 'status' => $came === null ? 'planned' : 'completed',
        'created_by' => $id[$organizers[0]], 'created_at' => $at(min($day, 0) - 20)]);
    foreach ($organizers as $who) {
        q('INSERT INTO event_organizers VALUES (?,?,?)', [$id[$key], $id[$who], $at(min($day, 0) - 20)]);
    }
    foreach ($registered as $i => $who) {
        q('INSERT INTO event_registrations VALUES (?,?,?)', [$id[$key], $id[$who], $at(min($day, 0) - 9 + $i, 10)]);
    }
    foreach ($came ?? [] as $who) {
        q('INSERT INTO attendance VALUES (?,?,?,?)', [$id[$key], $id[$who], $id[$organizers[0]], $at($day, $hour)]);
    }
}
unset($e);

// ---- Tasks: org, title, committee, event, assignee, priority, status, due day, given by, details --------
$tasks = [
    ['ieee', 'Reserve the computer labs for the night', 'technical', 'xtreme', 'feriel', 3, 'done', -4, 'yosr', 'Labs 1 and 2, from the evening before until the next morning.'],
    ['ieee', 'Confirm the team registrations', 'technical', 'xtreme', 'feriel', 3, 'doing', 5, 'yosr', 'Three people per team. Ask incomplete teams if they accept a new member.'],
    ['ieee', 'Write the schedule of the contest night', 'technical', 'xtreme', 'feriel', 2, 'todo', 11, 'yosr', 'Who opens the labs, who stays, and at what time.'],
    ['ieee', 'Find two volunteers to supervise the labs', 'technical', 'xtreme', 'feriel', 2, 'todo', -2, 'yosr', 'One for the evening, one for the early morning.'],
    ['ieee', 'Test the network in both labs', 'technical', 'xtreme', 'mohamed', 3, 'todo', 14, 'feriel', 'All the computers at the same time.'],
    ['ieee', 'Order coffee and breakfast', 'technical', 'xtreme', 'yassine', 1, 'todo', 16, 'feriel', ''],
    ['ieee', 'Design the IEEEXtreme 21 poster', 'comm', 'xtreme', 'eya', 2, 'done', -6, 'feriel', ''],
    ['ieee', 'Prepare the exercises for the Git session', 'technical', 'git', 'mohamed', 2, 'doing', 7, 'feriel', ''],
    ['ieee', 'Thank the IEEE Day speakers', null, 'ieeeday', 'feriel', 1, 'done', -70, 'yosr', ''],
    ['ieee', 'Prepare the IEEE Day programme', 'technical', 'ieeeday', 'feriel', 3, 'done', -80, 'yosr', ''],
    ['ieee', 'Take photos during IEEE Day', 'comm', 'ieeeday', 'chahrazed', 1, 'done', -74, 'eya', ''],
    ['ieee', 'Sort the photos of the year', 'comm', null, 'chahrazed', 1, 'todo', 20, 'eya', ''],
    ['enactus', 'Collect the presentations of the teams', 'projects', 'pitch', 'salma', 3, 'doing', 12, 'chahrazed', 'One file per team, ten slides maximum.'],
    ['enactus', 'Invite three members of the jury', null, 'pitch', 'syrine', 3, 'done', -3, 'syrine', ''],
    ['enactus', 'Prepare the score sheet', 'projects', 'pitch', 'yassine', 2, 'todo', 10, 'chahrazed', ''],
    ['enactus', 'Interview five possible customers', 'projects', null, 'yassine', 2, 'todo', -5, 'chahrazed', ''],
    ['sma', 'Send the invitations to the companies', 'companies', 'fair', 'yassine', 3, 'doing', 8, 'salma', ''],
    ['sma', 'Draw the plan of the stands', null, 'fair', 'salma', 2, 'todo', 18, 'salma', ''],
    ['sma', 'Find volunteers for the welcome desk', 'companies', 'fair', 'eya', 2, 'todo', 22, 'yassine', ''],
    ['sma', 'Book the main hall', null, 'fair', 'salma', 3, 'done', -8, 'salma', ''],
    ['sma', 'Update the assignment review checklist', 'quality', null, 'syrine', 1, 'todo', -1, 'salma', ''],
    ['securinets', 'Prepare six beginner puzzles', 'training', 'ctf', 'yassine', 3, 'doing', 8, 'mohamed', ''],
    ['securinets', 'Install the practice machines', 'training', 'ctf', 'yosr', 2, 'todo', 9, 'yassine', ''],
    ['securinets', 'Write the rules of the contest', null, 'ctf', 'mohamed', 2, 'done', -2, 'mohamed', ''],
    ['fahmologia', 'Write the one-page summary on variance', 'content', 'stats', 'syrine', 2, 'doing', 4, 'salma', ''],
    ['fahmologia', 'Choose the examples', 'content', 'stats', 'mohamed', 2, 'done', -1, 'salma', ''],
    ['fahmologia', 'List the subjects for next semester', null, null, 'eya', 1, 'todo', 25, 'eya', ''],
    ['zero', 'Borrow four sorting bins', 'campus', 'waste', 'syrine', 3, 'todo', 12, 'yosr', ''],
    ['zero', 'Collect books for the swap table', 'campus', 'waste', 'eya', 2, 'doing', 15, 'yosr', ''],
    ['zero', 'Ask for permission to use the courtyard', null, 'waste', 'chahrazed', 3, 'done', -5, 'chahrazed', ''],
];
$taskId = [];
foreach ($tasks as [$org, $title, $committee, $event, $who, $priority, $status, $due, $by, $details]) {
    $taskId[$title] = uuid();
    $add('tasks', ['id' => $taskId[$title], 'org_id' => $id[$org], 'title' => $title, 'description' => $details,
        'committee_id' => $committee ? $id[$committee] : null, 'event_id' => $event ? $id[$event] : null,
        'assignee_id' => $id[$who], 'priority' => $priority, 'status' => $status, 'due_at' => $at($due, 18),
        'completed_at' => $status === 'done' ? min($at($due, 10), $now) : null,
        'created_by' => $id[$by], 'created_at' => $at(min($due, 0) - 10)]);
}

// ---- Announcements --------------------------------------------------------------------
$announcements = [
    ['ieee', 'yosr', 'IEEEXtreme 21: registrations are open', "Teams of three, all levels. Register from the event page, then tell Feriel who is in your team.\n\nNo team yet? Register anyway, we will find you one.", 1, -3],
    ['ieee', 'yosr', 'Branch meeting on Wednesday', 'We meet at 13:00 in room 12. On the agenda: the contest night and the Git session.', 0, -8],
    ['ieee', 'yosr', 'Thank you for IEEE Day', 'The main hall was full of questions. The photos will be shared soon.', 0, -72],
    ['enactus', 'syrine', 'Pitch night: five minutes, not six', 'Practise with a timer. The microphone stops at five minutes, for everybody.', 1, -4],
    ['enactus', 'syrine', 'Two teams are looking for a designer', 'If you can draw a simple logo, speak to Chahrazed.', 0, -15],
    ['sma', 'salma', 'The Job Fair is open to every student', 'You do not have to be a member of SMA JE. Share the event with your class.', 1, -2],
    ['sma', 'salma', 'New review rule', 'Every document is read by a second person before it is sent to a client.', 0, -25],
    ['securinets', 'mohamed', 'Beginners, this one is for you', 'The next contest has no difficult category. Come with a friend and a charged laptop.', 0, -5],
    ['fahmologia', 'eya', 'Exam season: choose the next subject', 'Reply to Salma before Friday with the chapter you find most difficult.', 0, -1],
    ['zero', 'chahrazed', 'Bring a book, take a book', 'The swap table opens at 10:00 during the zero waste day.', 0, -2],
];
$newsId = [];
foreach ($announcements as [$org, $who, $title, $body, $important, $day]) {
    $newsId[$title] = uuid();
    $add('announcements', ['id' => $newsId[$title], 'org_id' => $id[$org], 'author_id' => $id[$who], 'title' => $title,
        'body' => $body, 'important' => $important, 'created_at' => $at($day, 9)]);
}

// ---- Organization Memory (no founding date: the real ones are not known here) ---------------------------------
$remember = function (string $org, string $who, string $title, string $text, string $category, ?string $kind, int $when,
                      array $with = [], ?string $event = null) use ($add, &$id): void {
    $entry = uuid();
    $add('memory_entries', ['id' => $entry, 'org_id' => $id[$org], 'title' => $title, 'description' => $text,
        'category' => $category, 'auto_kind' => $kind, 'occurred_at' => $when, 'event_id' => $event ? $id[$event] : null,
        'author_id' => $id[$who], 'created_at' => $when]);
    foreach ($with as $p) {
        q('INSERT INTO memory_people VALUES (?,?)', [$entry, $id[$p]]);
    }
};
$admin = array_map(fn($o) => $o[5], $orgs);
foreach ($orgs as $key => $o) {
    $remember($key, $o[5], 'A shared space on GATHER', 'From this day, projects and decisions are written here.', 'milestone', null, $at($o[6]), [$o[5]]);
}
foreach ($committees as [$org, $name, , $leader, , $day]) {
    $remember($org, $admin[$org], $name, '', 'committee', 'committee', $at($day), [$leader]);
}
$stories = [
    ['ieee', 'yosr', 'Feriel joins the organizing team', 'She proposed to prepare the contest with a written schedule. We have used it for every event since.', 'recruitment', -428, ['feriel', 'yosr']],
    ['ieee', 'yosr', 'One organizer per event is not enough', 'After a session that started an hour late, we decided that every large event has two organizers.', 'decision', -240, ['yosr', 'feriel', 'mohamed']],
    ['ieee', 'feriel', 'A shared checklist for the labs', 'Keys, network, sockets, coffee. The list is completed after each event.', 'project', -150, ['feriel', 'mohamed', 'yassine']],
    ['enactus', 'syrine', 'Every project starts with five interviews', 'A team cannot present an idea before speaking with five people who have the problem.', 'decision', -280, ['syrine', 'chahrazed']],
    ['enactus', 'chahrazed', 'First prototype: the reusable cup', 'Tested for one week at the cafeteria. Students liked it, washing was the difficult part.', 'project', -130, ['chahrazed', 'salma']],
    ['sma', 'salma', 'Company relations get their own committee', 'One person can no longer answer every company alone.', 'decision', -372, ['salma', 'yassine']],
    ['sma', 'syrine', 'A template for the final report', 'New members now write their first report in half the time.', 'achievement', -110, ['syrine', 'eya']],
    ['securinets', 'mohamed', 'Training comes before contests', 'Each contest is now prepared by two open workshops.', 'decision', -260, ['mohamed', 'yassine']],
    ['securinets', 'yassine', 'Our own practice machines', 'Three old computers were cleaned and prepared for the challenges.', 'project', -110, ['yassine', 'yosr']],
    ['fahmologia', 'eya', 'The one-page rule', 'If a summary does not fit on one page, the subject has not been understood yet.', 'decision', -290, ['eya', 'salma']],
    ['fahmologia', 'salma', 'New members from three different years', 'Older students explain, younger students ask the good questions.', 'recruitment', -88, ['salma', 'mohamed']],
    ['zero', 'chahrazed', 'Paper cups leave our meetings', 'Everybody brings a mug. The change took one week.', 'achievement', -210, ['chahrazed', 'yosr', 'syrine']],
    ['zero', 'yosr', 'Repairing before throwing away', 'The idea of the repair café came from a broken projector.', 'project', -95, ['yosr', 'eya']],
];
foreach ($stories as [$org, $who, $title, $text, $category, $day, $with]) {
    $remember($org, $who, $title, $text, $category, null, $at($day), $with);
}
foreach ($events as $key => [$org, $title, , $day, $hour, , , , $organizers, , $came, $text]) {
    if ($came !== null) {
        $remember($org, $organizers[0], $title, $text, 'event', 'event', $at($day, $hour), array_unique([...$organizers, ...$came]), $key);
        EventOps::refreshMemory($id[$key]);
    }
}

// ---- Resources ----------------------------------------------------------------------------------
$resources = [
    ['ieee', 'feriel', 'IEEEXtreme official site', 'https://ieeextreme.org', 'Rules of the contest and practice problems.', 'document'],
    ['ieee', 'mohamed', 'Git guides', 'https://github.com/git-guides', 'To read before the Git session.', 'document'],
    ['ieee', 'eya', 'Free icon set', 'https://fonts.google.com/icons', 'Icons for posters and slides.', 'design'],
    ['enactus', 'syrine', 'Enactus', 'https://enactus.org', 'Site of the international network.', 'contact'],
    ['enactus', 'chahrazed', 'The Sustainable Development Goals', 'https://sdgs.un.org/goals', 'Choose the goal your project answers.', 'document'],
    ['sma', 'salma', 'Europass CV', 'https://europass.europa.eu', 'A clear CV model, free and in several languages.', 'template'],
    ['securinets', 'yassine', 'OWASP Top Ten', 'https://owasp.org/www-project-top-ten/', 'The most frequent risks of web applications.', 'document'],
    ['securinets', 'mohamed', 'CTFtime', 'https://ctftime.org', 'Calendar of contests around the world.', 'other'],
    ['fahmologia', 'salma', 'Khan Academy: statistics', 'https://www.khanacademy.org/math/statistics-probability', 'Short videos and exercises.', 'document'],
    ['zero', 'chahrazed', '3ZERO Club', 'https://3zero.club', 'Site of the international network.', 'contact'],
    ['zero', 'yosr', 'Repair guides', 'https://www.ifixit.com', 'Step-by-step repairs, with photos.', 'document'],
];
foreach ($resources as $i => [$org, $who, $title, $url, $text, $category]) {
    $add('resources', ['id' => uuid(), 'org_id' => $id[$org], 'title' => $title, 'url' => $url, 'description' => $text,
        'category' => $category, 'added_by' => $id[$who], 'created_at' => $at(-60 + $i)]);
}

// ---- Notifications: who, organization, type, actor, subject, target, day, read ------------------------
$notifications = [
    ['feriel', 'zero', 'invited', 'chahrazed', '3ZERO ISG', $id['zero'], -2, 0],
    ['feriel', 'ieee', 'announcement', 'yosr', 'IEEEXtreme 21: registrations are open', $newsId['IEEEXtreme 21: registrations are open'], -3, 0],
    ['feriel', 'ieee', 'task_assigned', 'yosr', 'Confirm the team registrations', $taskId['Confirm the team registrations'], -5, 0],
    ['feriel', 'ieee', 'event_organizer', 'yosr', 'IEEEXtreme 21', $id['xtreme'], -20, 1],
    ['yosr', 'ieee', 'request', 'salma', 'IEEE ISG Student Branch', $id['ieee'], -1, 0],
    ['yosr', 'ieee', 'task_done', 'feriel', 'Reserve the computer labs for the night', $taskId['Reserve the computer labs for the night'], -4, 1],
    ['yosr', 'securinets', 'task_assigned', 'yassine', 'Install the practice machines', $taskId['Install the practice machines'], -6, 0],
    ['syrine', 'zero', 'task_assigned', 'yosr', 'Borrow four sorting bins', $taskId['Borrow four sorting bins'], -4, 0],
    ['syrine', 'sma', 'announcement', 'salma', 'The Job Fair is open to every student', $newsId['The Job Fair is open to every student'], -2, 0],
    ['chahrazed', 'securinets', 'invited', 'mohamed', 'SECURINETS ISG', $id['securinets'], -3, 0],
    ['chahrazed', 'ieee', 'task_assigned', 'eya', 'Sort the photos of the year', $taskId['Sort the photos of the year'], -7, 1],
    ['eya', 'sma', 'task_assigned', 'yassine', 'Find volunteers for the welcome desk', $taskId['Find volunteers for the welcome desk'], -3, 0],
    ['eya', 'zero', 'announcement', 'chahrazed', 'Bring a book, take a book', $newsId['Bring a book, take a book'], -2, 0],
    ['salma', 'fahmologia', 'announcement', 'eya', 'Exam season: choose the next subject', $newsId['Exam season: choose the next subject'], -1, 0],
    ['salma', 'enactus', 'task_assigned', 'chahrazed', 'Collect the presentations of the teams', $taskId['Collect the presentations of the teams'], -4, 0],
    ['mohamed', 'ieee', 'task_assigned', 'feriel', 'Test the network in both labs', $taskId['Test the network in both labs'], -3, 0],
    ['yassine', 'ieee', 'task_assigned', 'feriel', 'Order coffee and breakfast', $taskId['Order coffee and breakfast'], -3, 0],
    ['yassine', 'sma', 'task_assigned', 'salma', 'Send the invitations to the companies', $taskId['Send the invitations to the companies'], -6, 0],
];
foreach ($notifications as [$who, $org, $type, $actor, $subject, $target, $day, $read]) {
    $add('notifications', ['id' => uuid(), 'user_id' => $id[$who], 'org_id' => $id[$org], 'type' => $type,
        'actor' => $people[$actor][0], 'subject' => $subject, 'target_id' => $target, 'is_read' => $read, 'created_at' => $at($day, 10)]);
}
db()->commit();
echo "Demo data added. Log in with feriel@demo.gather.app / Gather2026\n";
