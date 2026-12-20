<?php
/** Loaded first by every endpoint: configuration, PDO, JSON answers, validation, sessions. */
declare(strict_types=1);

/** An error we expect (bad input, not allowed...). The app translates $errorCode. */
class ApiError extends Exception
{
    public string $errorCode;
    public int $http;

    public function __construct(string $errorCode, string $message, int $http = 400)
    {
        parent::__construct($message);
        $this->errorCode = $errorCode;
        $this->http = $http;
    }
}

// Unexpected error: details go to the server log, never to the client.
set_exception_handler(function (Throwable $e): void {
    if ($e instanceof ApiError) {
        respond(['success' => 0, 'code' => $e->errorCode, 'message' => $e->getMessage()], $e->http);
    }
    error_log('[GATHER] ' . $e);
    respond(['success' => 0, 'code' => 'server', 'message' => 'Unexpected server error.'], 500);
});

function respond(array $data, int $http = 200): void
{
    http_response_code($http);
    header('Content-Type: application/json; charset=utf-8');
    header('X-Content-Type-Options: nosniff');
    header('Cache-Control: no-store');
    echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_THROW_ON_ERROR);
    exit;
}

// ---- Database (PDO) ---------------------------------------------------------

function db(): PDO
{
    static $pdo = null;
    if ($pdo === null) {
        $c = require __DIR__ . '/../config.local.php';
        // The automated tests use another database, so they never touch real data.
        $name = getenv('GATHER_DB') ?: $c['db_name'];
        $pdo = new PDO("mysql:host={$c['db_host']};port={$c['db_port']};dbname=$name;charset=utf8mb4",
            $c['db_user'], $c['db_password'], [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false, // real prepared statements
            ]);
    }
    return $pdo;
}

/**
 * Starts a transaction that changes data. By default MariaDB shows a transaction the data as it was
 * at its first read. After waiting for a row lock that picture is old: two people could both get the
 * last seat. READ COMMITTED makes every read see what the others have just saved.
 */
function begin_write(): void
{
    db()->exec('SET TRANSACTION ISOLATION LEVEL READ COMMITTED'); // for the next transaction only
    db()->beginTransaction();
}

/** Runs a prepared statement. User values always travel in $params, never inside $sql. */
function q(string $sql, array $params = []): PDOStatement
{
    $st = db()->prepare($sql);
    $st->execute($params);
    return $st;
}

function row(string $sql, array $params = []): ?array
{
    return q($sql, $params)->fetch() ?: null;
}

function rows(string $sql, array $params = []): array
{
    return q($sql, $params)->fetchAll();
}

function value(string $sql, array $params = [])
{
    $v = q($sql, $params)->fetchColumn();
    return $v === false ? null : $v;
}

/** Pictures are stored outside the public folder; the automated tests have their own folder. */
function image_file(string $id): string
{
    $folder = __DIR__ . '/../storage/' . (getenv('GATHER_DB') ? 'test-images' : 'images');
    if (!is_dir($folder)) {
        mkdir($folder);
    }
    return "$folder/$id";
}

function uuid(): string
{
    $b = random_bytes(16);
    $b[6] = chr(ord($b[6]) & 0x0f | 0x40);
    $b[8] = chr(ord($b[8]) & 0x3f | 0x80);
    return vsprintf('%s%s-%s-%s-%s-%s%s%s', str_split(bin2hex($b), 4));
}

// ---- Request reading and validation -------------------------------------------

const MAX_TIME = 4102444800; // year 2100

function require_method(string $method): void
{
    if ($_SERVER['REQUEST_METHOD'] !== $method) {
        throw new ApiError('method', "Use $method for this endpoint.", 405);
    }
}

/** Body of a POST request, sent as JSON. */
function json_body(): array
{
    $data = json_decode(file_get_contents('php://input'), true);
    if (!is_array($data)) {
        throw new ApiError('invalid', 'The request body must be JSON.');
    }
    return $data;
}

function text(array $p, string $key, int $max, bool $required = false): string
{
    $v = $p[$key] ?? '';
    if (!is_string($v)) {
        throw new ApiError('invalid', "$key must be text.");
    }
    $v = trim($v);
    if ($required && $v === '') {
        throw new ApiError('invalid', "$key is required.");
    }
    if (mb_strlen($v) > $max) {
        throw new ApiError('invalid', "$key is too long (maximum $max).");
    }
    return $v;
}

function one_of(array $p, string $key, array $allowed): string
{
    $v = $p[$key] ?? null;
    if (!in_array($v, $allowed, true)) {
        throw new ApiError('invalid', "$key has an unknown value.");
    }
    return $v;
}

function id_of(array $p, $key): string
{
    $v = $p[$key] ?? null;
    if (!is_string($v) || !preg_match('/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/D', $v)) {
        throw new ApiError('invalid', "$key is not a valid id.");
    }
    return $v;
}

function optional_id(array $p, string $key): ?string
{
    return empty($p[$key]) ? null : id_of($p, $key);
}

function integer(array $p, string $key, int $min, int $max): int
{
    $v = $p[$key] ?? null;
    if (!is_int($v) || $v < $min || $v > $max) {
        throw new ApiError('invalid', "$key is out of range.");
    }
    return $v;
}

function optional_int(array $p, string $key, int $min, int $max): ?int
{
    return isset($p[$key]) ? integer($p, $key, $min, $max) : null;
}

/** Passwords: bcrypt ignores everything after 72 bytes, so longer ones are refused. */
function strong_password($password): string
{
    if (!is_string($password) || strlen($password) < 8 || strlen($password) > 72
        || !preg_match('/\pL/u', $password) || !preg_match('/\d/', $password)) {
        throw new ApiError('weak_password', 'Use 8 to 72 characters with at least one letter and one digit.');
    }
    return $password;
}

// ---- Sessions -----------------------------------------------------------------

const SESSION_SECONDS = 30 * 24 * 3600;

function create_session(string $userId): string
{
    $token = bin2hex(random_bytes(32));
    q('DELETE FROM auth_tokens WHERE expires_at < ?', [time()]);
    q('INSERT INTO auth_tokens VALUES (?,?,?)', [hash('sha256', $token), $userId, time() + SESSION_SECONDS]);
    return $token;
}

function bearer_token(): string
{
    $h = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
    return preg_match('/^Bearer ([0-9a-f]{64})$/D', $h, $m) ? $m[1] : '';
}

/** Returns the connected user's row, or stops with HTTP 401. */
function require_user(): array
{
    $user = row('SELECT u.* FROM auth_tokens t JOIN users u ON u.id = t.user_id
                 WHERE t.token_hash = ? AND t.expires_at > ?', [hash('sha256', bearer_token()), time()]);
    if (!$user) {
        throw new ApiError('session', 'Please log in again.', 401);
    }
    return $user;
}

/** The user without the password hash. */
function public_user(array $u): array
{
    return ['id' => $u['id'], 'full_name' => $u['full_name'], 'email' => $u['email'],
        'university' => $u['university'], 'bio' => $u['bio'], 'avatar_id' => $u['avatar_id'], 'version' => $u['version']];
}

require_once __DIR__ . '/Access.php';
