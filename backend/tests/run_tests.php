<?php
/**
 * Integration tests of the API: real HTTP requests, real MariaDB, separate database "gather_test".
 * Run:  C:\xampp\php\php.exe backend\tests\run_tests.php      (MariaDB must be started)
 * The gather_test database is dropped and recreated at each run. "gather" is never touched.
 */
declare(strict_types=1);
error_reporting(E_ALL);
putenv('GATHER_DB=gather_test');
$config = require __DIR__ . '/../config.local.php';
$pdo = new PDO("mysql:host={$config['db_host']};port={$config['db_port']};charset=utf8mb4", $config['db_user'],
    $config['db_password'], [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]);
$pdo->exec('DROP DATABASE IF EXISTS gather_test');
$pdo->exec('CREATE DATABASE gather_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci');
$pdo->exec('USE gather_test');
$sql = preg_replace('/^--.*$/m', '', file_get_contents(__DIR__ . '/../../database/schema.sql'));
foreach (array_filter(array_map('trim', explode(';', $sql))) as $statement) {
    $pdo->exec($statement);
}

// Two servers, so that two requests can really run at the same time.
$log = sys_get_temp_dir() . '/gather_test_server.log';
$servers = [];
foreach ([8097, 8098] as $port) {
    $servers[] = proc_open([PHP_BINARY, '-S', "127.0.0.1:$port", '-t', __DIR__ . '/../public'],
        [['pipe', 'r'], ['file', $log, 'a'], ['file', $log, 'a']], $pipes);
}
register_shutdown_function(function () use ($servers): void {
    foreach ($servers as $s) {
        proc_terminate($s);
    }
});

$passed = 0;
$failures = [];
function check(string $what, bool $ok, $detail = ''): void
{
    global $passed, $failures;
    if ($ok) {
        $passed++;
        echo "  ok    $what\n";
    } else {
        $failures[] = $what;
        echo "  FAIL  $what  " . (is_string($detail) ? $detail : json_encode($detail)) . "\n";
    }
}
function section(string $name): void
{
    echo "\n$name\n";
}

function request(string $method, string $path, ?string $token = null, $body = null, int $port = 8097)
{
    $ch = curl_init("http://127.0.0.1:$port/api/$path");
    $headers = ['Content-Type: application/json'];
    if ($token) {
        $headers[] = "Authorization: Bearer $token";
    }
    curl_setopt_array($ch, [CURLOPT_CUSTOMREQUEST => $method, CURLOPT_RETURNTRANSFER => true, CURLOPT_HTTPHEADER => $headers,
        CURLOPT_TIMEOUT => 20]);
    if ($body !== null) {
        curl_setopt($ch, CURLOPT_POSTFIELDS, is_string($body) ? $body : json_encode($body));
    }
    return $ch;
}
/** Sends a request; the HTTP status is added under "http". */
function call(string $method, string $path, ?string $token = null, $body = null): array
{
    $ch = request($method, $path, $token, $body);
    $text = (string) curl_exec($ch);
    return (json_decode($text, true) ?? ['raw' => $text]) + ['http' => curl_getinfo($ch, CURLINFO_RESPONSE_CODE)];
}
function id(): string
{
    $h = bin2hex(random_bytes(16));
    return substr($h, 0, 8) . '-' . substr($h, 8, 4) . '-4' . substr($h, 13, 3) . '-8' . substr($h, 17, 3) . '-' . substr($h, 20);
}
function op(string $type, array $payload): array
{
    return ['op_id' => id(), 'type' => $type, 'payload' => $payload];
}
/** Sends one operation and returns "applied" or the error code. */
function push(string $token, string $type, array $payload): string
{
    $r = call('POST', 'sync_push.php', $token, ['operations' => [op($type, $payload)]]);
    $result = $r['results'][0] ?? ['status' => 'http' . $r['http'], 'code' => json_encode($r)];
    return $result['status'] === 'applied' ? 'applied' : $result['code'];
}
function pull(string $token): array
{
    return call('GET', 'sync_pull.php', $token)['tables'];
}
function pick(array $rows, array $where): ?array
{
    foreach ($rows as $r) {
        if (array_intersect_assoc($where, $r) == $where) {
            return $r;
        }
    }
    return null;
}
function one(string $sql, array $params = [])
{
    global $pdo;
    $st = $pdo->prepare($sql);
    $st->execute($params);
    return $st->fetchColumn();
}

for ($i = 0; $i < 50 && @!fsockopen('127.0.0.1', 8098, $n, $s, 0.2); $i++) {
    usleep(100000);
}

section('Authentication');
check('health answers', call('GET', 'health.php')['success'] === 1);
$people = [];
foreach (['ana', 'ben', 'cleo', 'dan'] as $who) {
    $r = call('POST', 'register.php', null, ['full_name' => ucfirst($who) . ' Test', 'email' => "$who@test.tn", 'password' => 'Password1', 'university' => 'ISI']);
    $people[$who] = ['token' => $r['token'] ?? '', 'id' => $r['user']['id'] ?? ''];
}
check('register returns a token', strlen($people['ana']['token']) === 64);
check('answer never contains the hash', !isset($r['user']['password_hash']));
check('password stored hashed', password_verify('Password1', one("SELECT password_hash FROM users WHERE email='ana@test.tn'")));
check('token stored hashed', one('SELECT COUNT(*) FROM auth_tokens WHERE token_hash = ?', [$people['ana']['token']]) == 0);
$new = ['full_name' => 'X', 'email' => 'x@test.tn', 'password' => 'Password1'];
check('duplicate e-mail refused', call('POST', 'register.php', null, ['email' => 'ANA@test.tn'] + $new)['code'] === 'email_taken');
check('weak password refused', call('POST', 'register.php', null, ['password' => 'password'] + $new)['code'] === 'weak_password');
check('bad e-mail refused', call('POST', 'register.php', null, ['email' => 'nope'] + $new)['code'] === 'bad_email');
check('empty name refused', call('POST', 'register.php', null, ['full_name' => '  '] + $new)['code'] === 'invalid');
check('login works', call('POST', 'login.php', null, ['email' => 'Ana@test.tn', 'password' => 'Password1'])['success'] === 1);
check('wrong password refused', call('POST', 'login.php', null, ['email' => 'ana@test.tn', 'password' => 'x'])['http'] === 401);
check('SQL injection is only text', call('POST', 'login.php', null, ['email' => "' OR 1=1 -- ", 'password' => "' OR '1'='1"])['code'] === 'bad_login');
check('no token = 401', call('GET', 'sync_pull.php')['http'] === 401);
check('wrong method = 405', call('GET', 'login.php')['http'] === 405);
check('invalid JSON = 400', call('POST', 'login.php', null, '{oops')['http'] === 400);
for ($i = 0; $i < 8; $i++) {
    call('POST', 'login.php', null, ['email' => 'dan@test.tn', 'password' => 'x']);
}
check('login blocked after 8 failures', call('POST', 'login.php', null, ['email' => 'dan@test.tn', 'password' => 'Password1'])['http'] === 429);
$second = call('POST', 'login.php', null, ['email' => 'cleo@test.tn', 'password' => 'Password1'])['token'];
check('wrong current password refused', call('POST', 'password.php', $second, ['current' => 'x', 'new' => 'Password2'])['code'] === 'bad_current');
check('password changed', call('POST', 'password.php', $second, ['current' => 'Password1', 'new' => 'Password2'])['success'] === 1);
check('other sessions closed', call('GET', 'sync_pull.php', $people['cleo']['token'])['http'] === 401);
call('POST', 'logout.php', $second);
check('logout ends the session', call('GET', 'sync_pull.php', $second)['http'] === 401);
$people['cleo']['token'] = call('POST', 'login.php', null, ['email' => 'cleo@test.tn', 'password' => 'Password2'])['token'];

['ana' => $ana, 'ben' => $ben, 'cleo' => $cleo, 'dan' => $dan] = $people;
$A = $ana['token'];
$B = $ben['token'];
$C = $cleo['token'];
$D = $dan['token'];

section('Organizations and memberships');
$org = id();
$orgData = ['id' => $org, 'name' => 'Club', 'tagline' => '', 'description' => '', 'category' => 'tech', 'visibility' => 'public'];
check('create organization', push($A, 'org.save', $orgData) === 'applied');
$t = pull($A);
check('creator is administrator', pick($t['memberships'], ['org_id' => $org, 'user_id' => $ana['id']])['role_id'] === 'admin');
check('foundation written in memory', pick($t['memory_entries'], ['org_id' => $org])['auto_kind'] === 'founded');
$code = pick($t['organizations'], ['id' => $org])['invite_code'];
check('visitor discovers it without the code', array_key_exists('invite_code', $o = pick(pull($B)['organizations'], ['id' => $org])) && $o['invite_code'] === null);
check('visitor sees no internal data', pull($B)['memory_entries'] === []);
check('membership request', push($B, 'membership.request', ['org_id' => $org]) === 'applied');
check('request sent twice = one row', push($B, 'membership.request', ['org_id' => $org]) === 'applied'
    && one("SELECT COUNT(*) FROM memberships WHERE org_id = ? AND user_id = ?", [$org, $ben['id']]) == 1);
check('pending person sees no internal data', pull($B)['memory_entries'] === []);
check('administrator is notified', pick(pull($A)['notifications'], ['type' => 'request']) !== null);
check('outsider cannot approve', push($B, 'membership.decide', ['org_id' => $org, 'user_id' => $ben['id'], 'approve' => 1]) === 'forbidden');
check('administrator approves', push($A, 'membership.decide', ['org_id' => $org, 'user_id' => $ben['id'], 'approve' => 1]) === 'applied');
check('member now sees the content', count(pull($B)['memory_entries']) === 1);
check('member does not see the code', pick(pull($B)['organizations'], ['id' => $org])['invite_code'] === null);
check('member cannot edit the organization', push($B, 'org.save', ['base_version' => 1] + $orgData) === 'forbidden');
check('member cannot promote themselves', push($B, 'membership.role', ['org_id' => $org, 'user_id' => $ben['id'], 'role_id' => 'admin']) === 'forbidden');
check('last administrator cannot leave', push($A, 'membership.leave', ['org_id' => $org]) === 'last_admin');
check('last administrator cannot be demoted', push($A, 'membership.role', ['org_id' => $org, 'user_id' => $ana['id'], 'role_id' => 'member']) === 'last_admin');
check('invitation of unknown e-mail', push($A, 'membership.invite', ['org_id' => $org, 'email' => 'ghost@test.tn']) === 'no_account');
check('invitation by e-mail', push($A, 'membership.invite', ['org_id' => $org, 'email' => 'cleo@test.tn']) === 'applied');
check('invitation accepted', push($C, 'membership.respond', ['org_id' => $org, 'accept' => 1]) === 'applied');
check('same person, other role in another organization', push($B, 'org.save', ['id' => $orgB = id(), 'name' => 'Secret', 'visibility' => 'private'] + $orgData) === 'applied'
    && pick(pull($B)['memberships'], ['org_id' => $orgB, 'user_id' => $ben['id']])['role_id'] === 'admin'
    && pick(pull($B)['memberships'], ['org_id' => $org, 'user_id' => $ben['id']])['role_id'] === 'member');
check('private organization is invisible', pick(pull($D)['organizations'], ['id' => $orgB]) === null);
check('private organization refuses requests', push($D, 'membership.request', ['org_id' => $orgB]) === 'invite_only');
check('wrong code', call('POST', 'join.php', $D, ['code' => 'NOPE'])['code'] === 'bad_code');
$codeB = pick(pull($B)['organizations'], ['id' => $orgB])['invite_code'];
check('join with the code', call('POST', 'join.php', $D, ['code' => strtolower($codeB)])['org_id'] === $orgB);
push($B, 'org.new_code', ['org_id' => $orgB]);
check('old code stops working', call('POST', 'join.php', $A, ['code' => $codeB])['code'] === 'bad_code');

section('Committees and tasks');
$com = id();
check('create committee with leader', push($A, 'committee.save', ['id' => $com, 'org_id' => $org, 'name' => 'Logistics', 'description' => '', 'leader_id' => $ben['id']]) === 'applied');
check('leader receives the leader role', pick(pull($B)['memberships'], ['org_id' => $org, 'user_id' => $ben['id']])['role_id'] === 'leader');
$task = ['id' => $taskId = id(), 'org_id' => $org, 'title' => 'Book room', 'description' => '', 'committee_id' => $com, 'event_id' => null, 'assignee_id' => $cleo['id'], 'priority' => 3, 'due_at' => time() + 9999];
check('leader creates a task in their committee', push($B, 'task.save', $task) === 'applied');
check('leader cannot create outside their committee', push($B, 'task.save', ['id' => id(), 'committee_id' => null] + $task) === 'forbidden');
check('plain member cannot create tasks', push($C, 'task.save', ['id' => id()] + $task) === 'forbidden');
check('assignee is notified', pick(pull($C)['notifications'], ['type' => 'task_assigned']) !== null);
check('assignee changes the status', push($C, 'task.status', ['id' => $taskId, 'status' => 'done']) === 'applied');
check('outsider cannot change the status', push($D, 'task.status', ['id' => $taskId, 'status' => 'todo']) === 'forbidden');
check('cannot assign to an outsider', push($A, 'task.save', ['id' => id(), 'assignee_id' => $dan['id']] + $task) === 'forbidden');
check('invalid priority refused', push($A, 'task.save', ['id' => id(), 'priority' => 9] + $task) === 'invalid');
check('leader manages their committee members', push($B, 'committee.member', ['committee_id' => $com, 'user_id' => $cleo['id'], 'member' => 1]) === 'applied');
check('leader cannot be removed from their committee', push($A, 'committee.member', ['committee_id' => $com, 'user_id' => $ben['id'], 'member' => 0]) === 'is_leader');

section('Events, capacity and attendance');
$event = ['id' => $ev = id(), 'org_id' => $org, 'title' => 'Workshop', 'description' => '', 'location' => 'Lab', 'latitude' => 36.8, 'longitude' => 10.2, 'starts_at' => time() - 60, 'ends_at' => time() + 3600, 'capacity' => 1, 'image_id' => null];
check('create event', push($A, 'event.save', $event) === 'applied');
check('leader cannot create events', push($B, 'event.save', ['id' => id()] + $event) === 'forbidden');
check('end before start refused', push($A, 'event.save', ['id' => id(), 'ends_at' => 5] + $event) === 'invalid');
check('outsider cannot register', push($D, 'event.register', ['event_id' => $ev, 'registered' => 1]) === 'forbidden');
$multi = curl_multi_init();
$race = [];
foreach ([[8097, $B], [8098, $C]] as [$port, $token]) {
    $ch = request('POST', 'sync_push.php', $token, ['operations' => [op('event.register', ['event_id' => $ev, 'registered' => 1])]], $port);
    curl_multi_add_handle($multi, $ch);
    $race[] = $ch;
}
// Hold the event row for a moment: both requests are then really waiting for it together.
$pdo->beginTransaction();
one('SELECT id FROM events WHERE id = ? FOR UPDATE', [$ev]);
$release = microtime(true) + 1;
do {
    curl_multi_exec($multi, $running);
    curl_multi_select($multi, 0.1);
    if ($pdo->inTransaction() && microtime(true) > $release) {
        $pdo->commit();
    }
} while ($running);
$codes = array_map(fn($ch) => json_decode(curl_multi_getcontent($ch), true)['results'][0]['status'], $race);
sort($codes);
check('two people, one seat, same moment: one wins', $codes === ['applied', 'rejected'], $codes);
$winner = one('SELECT user_id FROM event_registrations WHERE event_id = ?', [$ev]);
check('attendance recorded by leader', push($B, 'event.attendance', ['event_id' => $ev, 'user_id' => $winner, 'attended' => 1]) === 'applied');
check('attendance needs a registration', push($A, 'event.attendance', ['event_id' => $ev, 'user_id' => $ana['id'], 'attended' => 1]) === 'not_registered');
check('attendance is a manager action', push($D, 'event.attendance', ['event_id' => $ev, 'user_id' => $winner, 'attended' => 1]) === 'forbidden');
push($A, 'task.save', ['id' => $prep = id(), 'event_id' => $ev] + $task);
push($A, 'task.status', ['id' => $prep, 'status' => 'done']);
check('complete event', push($A, 'event.status', ['id' => $ev, 'status' => 'completed']) === 'applied');
$memory = pick(pull($A)['memory_entries'], ['event_id' => $ev]);
check('memory entry with real numbers', $memory['attendance_count'] === 1 && $memory['tasks_done'] === 1, $memory);
push($A, 'event.attendance', ['event_id' => $ev, 'user_id' => $winner, 'attended' => 0]);
check('memory follows corrections', pick(pull($A)['memory_entries'], ['event_id' => $ev])['attendance_count'] === 0);
check('registration closed afterwards', push($A, 'event.register', ['event_id' => $ev, 'registered' => 1]) === 'event_closed');
$future = ['id' => $ev2 = id(), 'starts_at' => time() + 9000, 'ends_at' => time() + 9999, 'capacity' => null] + $event;
push($A, 'event.save', $future);
check('future event cannot be completed', push($A, 'event.status', ['id' => $ev2, 'status' => 'completed']) === 'too_early');

section('Organizers, and events open to everybody');
$mine = fn(string $token, string $event, string $user) => pick(pull($token)['event_organizers'], ['event_id' => $event, 'user_id' => $user]) !== null;
check('creator becomes organizer', $mine($A, $ev2, $ana['id']));
check('organizing is not attending', pick(pull($A)['event_registrations'], ['event_id' => $ev2]) === null);
check('plain member cannot edit an event', push($C, 'event.save', ['base_version' => 1, 'title' => 'Mine'] + $future) === 'forbidden');
check('plain member cannot name themselves organizer', push($C, 'event.organizer', ['event_id' => $ev2, 'user_id' => $cleo['id'], 'organizer' => 1]) === 'forbidden');
check('outsider cannot become organizer', push($A, 'event.organizer', ['event_id' => $ev2, 'user_id' => $dan['id'], 'organizer' => 1]) === 'forbidden');
check('administrator names an organizer', push($A, 'event.organizer', ['event_id' => $ev2, 'user_id' => $cleo['id'], 'organizer' => 1]) === 'applied');
check('organizer is notified', pick(pull($C)['notifications'], ['type' => 'event_organizer', 'target_id' => $ev2]) !== null);
check('organizer edits this event', push($C, 'event.save', ['base_version' => 1, 'title' => 'Better title'] + $future) === 'applied');
check('... but not another event', push($C, 'event.status', ['id' => $ev, 'status' => 'cancelled']) === 'forbidden');
check('... and cannot create events', push($C, 'event.save', ['id' => id()] + $future) === 'forbidden');
check('organizer creates a preparation task', push($C, 'task.save', ['id' => $prep2 = id(), 'committee_id' => null, 'event_id' => $ev2] + $task) === 'applied');
check('... but no task elsewhere', push($C, 'task.save', ['id' => id(), 'committee_id' => null, 'event_id' => $ev] + $task) === 'forbidden');
check('... and cannot move it out of the event', push($C, 'task.save', ['id' => $prep2, 'committee_id' => null, 'event_id' => null, 'base_version' => 1] + $task) === 'forbidden');
check('visitor does not see a reserved event', pick(pull($D)['events'], ['id' => $ev2]) === null);
check('organizer opens it to every student', push($C, 'event.save', ['base_version' => 2, 'open_to_all' => 1, 'title' => 'Open day'] + $future) === 'applied');
$seen = pick(pull($D)['events'], ['id' => $ev2]);
check('visitor now sees it', $seen !== null && $seen['title'] === 'Open day');
check('visitor registers without being a member', push($D, 'event.register', ['event_id' => $ev2, 'registered' => 1]) === 'applied'
    && one('SELECT COUNT(*) FROM memberships WHERE org_id = ? AND user_id = ?', [$org, $dan['id']]) == 0);
push($B, 'event.register', ['event_id' => $ev2, 'registered' => 1]);
$t = pull($D);
check('visitor sees a number, not the names', pick($t['events'], ['id' => $ev2])['other_registered'] === 1
    && array_column(array_filter($t['event_registrations'], fn($r) => $r['event_id'] === $ev2), 'user_id') === [$dan['id']]);
check('visitor sees no internal content', pick($t['tasks'], ['org_id' => $org]) === null && pick($t['announcements'], ['org_id' => $org]) === null);
$guest = pick(pull($A)['people'], ['id' => $dan['id']]);
check('members see the guest without an e-mail', $guest !== null && $guest['full_name'] === 'Dan Test' && $guest['email'] === '');
check('closing it again keeps the guest', push($C, 'event.save', ['base_version' => 3, 'title' => 'Workshop 2'] + $future) === 'applied'
    && pick(pull($D)['events'], ['id' => $ev2]) !== null);
check('guest can cancel', push($D, 'event.register', ['event_id' => $ev2, 'registered' => 0]) === 'applied' && pick(pull($D)['events'], ['id' => $ev2]) === null);
check('organizer removed', push($A, 'event.organizer', ['event_id' => $ev2, 'user_id' => $cleo['id'], 'organizer' => 0]) === 'applied'
    && push($C, 'event.status', ['id' => $ev2, 'status' => 'cancelled']) === 'forbidden');
push($A, 'task.delete', ['id' => $prep2]);

section('Synchronization');
$op = op('announcement.save', ['id' => $an = id(), 'org_id' => $org, 'title' => 'Hello', 'body' => 'Été, عربي', 'important' => 0]);
$twice = [call('POST', 'sync_push.php', $A, ['operations' => [$op]]), call('POST', 'sync_push.php', $A, ['operations' => [$op]])];
check('same operation twice: both acknowledged', $twice[0]['results'][0]['status'] === 'applied' && $twice[1]['results'][0]['status'] === 'applied');
check('... but executed once', one('SELECT COUNT(*) FROM announcements WHERE id = ?', [$an]) == 1
    && one("SELECT COUNT(*) FROM notifications WHERE type = 'announcement' AND user_id = ?", [$ben['id']]) == 1);
check('accents and Arabic preserved', pick(pull($B)['announcements'], ['id' => $an])['body'] === 'Été, عربي');
$edit = ['id' => $an, 'org_id' => $org, 'body' => 'x', 'important' => 0, 'base_version' => 1];
check('edit from the right version', push($A, 'announcement.save', ['title' => 'Phone 1'] + $edit) === 'applied');
check('edit from an old version = conflict', push($A, 'announcement.save', ['title' => 'Phone 2'] + $edit) === 'conflict');
check('server version is kept', one('SELECT title FROM announcements WHERE id = ?', [$an]) === 'Phone 1');
$r = call('POST', 'sync_push.php', $A, ['operations' => [
    op('announcement.save', ['title' => 'A', 'base_version' => 1] + $edit), op('announcement.save', ['title' => 'B', 'base_version' => 2] + $edit),
    op('event.register', ['event_id' => $ev2, 'registered' => 1])]]);
check('later edit does not jump over a conflict, others continue',
    array_column($r['results'], 'status') === ['conflict', 'conflict', 'applied'], $r);
check('rejected operation changed nothing', one('SELECT title FROM announcements WHERE id = ?', [$an]) === 'Phone 1');
check('unknown action refused', push($A, 'users.drop', []) === 'invalid');
check('member cannot publish', push($C, 'announcement.save', ['id' => id(), 'title' => 'T'] + $edit) === 'forbidden');
check('cannot mix two organizations', push($B, 'task.save', ['id' => id(), 'org_id' => $orgB, 'assignee_id' => null] + $task) === 'invalid');

section('Memory, resources, images, profile');
$entry = ['id' => $mem = id(), 'org_id' => $org, 'title' => 'Award', 'description' => '', 'category' => 'achievement', 'occurred_at' => time() - 9999, 'event_id' => null, 'image_id' => null, 'people' => [$ben['id']]];
check('leader writes in memory', push($B, 'memory.save', $entry) === 'applied');
check('person of another organization refused', push($B, 'memory.save', ['id' => id(), 'people' => [$dan['id']]] + $entry) === 'invalid');
check('member cannot write', push($C, 'memory.save', ['id' => id()] + $entry) === 'forbidden');
$auto = pick(pull($A)['memory_entries'], ['auto_kind' => 'founded', 'org_id' => $org])['id'];
check('official history cannot be deleted', push($A, 'memory.delete', ['id' => $auto]) === 'protected');
check('dangerous link refused', push($B, 'resource.save', $res = ['id' => id(), 'org_id' => $org, 'title' => 'R', 'url' => 'javascript:alert(1)', 'description' => '', 'category' => 'document']) === 'bad_url');
check('resource saved', push($B, 'resource.save', ['url' => 'https://example.org/a'] + $res) === 'applied');
$img = id();
$png = base64_decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==');
check('script disguised as image refused', call('POST', "image_upload.php?id=$img&org_id=$org", $A, '<?php echo 1;')['http'] === 415);
check('image stored', call('POST', "image_upload.php?id=$img&org_id=$org", $A, $png)['success'] === 1);
check('member downloads it', call('GET', "image.php?id=$img", $C)['raw'] === $png);
check('outsider cannot', call('GET', "image.php?id=$img", $D)['http'] === 404);
check('plain member cannot upload', call('POST', 'image_upload.php?id=' . id() . "&org_id=$org", $C, $png)['http'] === 403);
@unlink(__DIR__ . "/../storage/test-images/$img");
// Profile pictures
$face = id();
check('profile picture uploaded by a plain member', call('POST', "image_upload.php?id=$face", $C, $png)['success'] === 1);
check('nobody else can use it', push($B, 'profile.avatar', ['avatar_id' => $face]) === 'forbidden');
check('a picture of an organization is not a profile picture', push($A, 'profile.avatar', ['avatar_id' => $img]) === 'forbidden');
check('own profile picture set', push($C, 'profile.avatar', ['avatar_id' => $face]) === 'applied');
check('an id sent for another account is ignored', push($B, 'profile.avatar', ['avatar_id' => null, 'id' => $cleo['id'], 'user_id' => $cleo['id']]) === 'applied'
    && one('SELECT avatar_id FROM users WHERE id = ?', [$cleo['id']]) === $face);
check('members see it', pick(pull($A)['people'], ['id' => $cleo['id']])['avatar_id'] === $face && call('GET', "image.php?id=$face", $A)['raw'] === $png);
check('stranger cannot download it', call('GET', "image.php?id=$face", $D)['http'] === 404);
call('POST', 'image_upload.php?id=' . ($face2 = id()), $C, $png);
check('replacing it deletes the old file', push($C, 'profile.avatar', ['avatar_id' => $face2]) === 'applied'
    && call('GET', "image.php?id=$face", $C)['http'] === 404 && !is_file(__DIR__ . "/../storage/test-images/$face"));
check('picture removed', push($C, 'profile.avatar', ['avatar_id' => null]) === 'applied'
    && pick(pull($C)['people'], ['id' => $cleo['id']])['avatar_id'] === null && !is_file(__DIR__ . "/../storage/test-images/$face2"));
check('picture does not touch the version of the profile', (int) one('SELECT version FROM users WHERE id = ?', [$cleo['id']]) === 1);
check('profile updated', push($A, 'profile.update', ['full_name' => 'Ana B', 'university' => 'ISI', 'bio' => 'Hi', 'base_version' => 1]) === 'applied'
    && pick(pull($A)['people'], ['id' => $ana['id']])['full_name'] === 'Ana B');
check('preferences updated', push($A, 'preferences.update', ['notify_tasks' => 0, 'notify_events' => 1, 'notify_announcements' => 1, 'reminder_hours' => 2]) === 'applied'
    && pull($A)['preferences'][0]['reminder_hours'] === 2);
check('notifications marked read', push($A, 'notification.read', []) === 'applied' && pick(pull($A)['notifications'], ['is_read' => 0]) === null);

section('Change of leadership');
check('second administrator named', push($A, 'membership.role', ['org_id' => $org, 'user_id' => $ben['id'], 'role_id' => 'admin']) === 'applied');
$before = count(pull($B)['memory_entries']);
check('the first one can now leave', push($A, 'membership.leave', ['org_id' => $org]) === 'applied');
$t = pull($B);
check('memory survives', count($t['memory_entries']) === $before && pick($t['memory_entries'], ['auto_kind' => 'leadership']) !== null);
check('former member keeps a name, not an e-mail', ($p = pick($t['people'], ['id' => $ana['id']]))['full_name'] === 'Ana B' && $p['email'] === '');
check('former member sees nothing anymore', pick(pull($A)['tasks'], ['org_id' => $org]) === null);
$pdo->prepare('INSERT IGNORE INTO event_registrations VALUES (?,?,?)')->execute([$ev, $cleo['id'], time()]); // even if registered
check('removed member loses access', push($B, 'membership.remove', ['org_id' => $org, 'user_id' => $cleo['id']]) === 'applied' && pull($C)['events'] === []);

echo "\n" . str_repeat('-', 60) . "\n$passed passed, " . count($failures) . " failed\n";
foreach ($failures as $f) {
    echo "FAILED: $f\n";
}
exit($failures ? 1 : 0);
