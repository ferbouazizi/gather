<?php
// POST {email, password} -> {token, user}
require __DIR__ . '/../../src/bootstrap.php';
require_method('POST');
$p = json_body();
$email = strtolower(text($p, 'email', 190, true));
$password = is_string($p['password'] ?? null) ? $p['password'] : '';
q('DELETE FROM login_failures WHERE failed_at < ?', [time() - 900]);
if ((int) value('SELECT COUNT(*) FROM login_failures WHERE email = ?', [$email]) >= 8) {
    throw new ApiError('too_many', 'Too many attempts. Try again in 15 minutes.', 429);
}
$user = row('SELECT * FROM users WHERE email = ?', [$email]);
if ($user) {
    $ok = password_verify($password, $user['password_hash']);
} else {
    password_hash($password, PASSWORD_DEFAULT); // same duration, so nobody can guess which e-mails exist
    $ok = false;
}
if (!$ok) {
    q('INSERT INTO login_failures (email, failed_at) VALUES (?,?)', [$email, time()]);
    throw new ApiError('bad_login', 'Wrong e-mail or password.', 401);
}
q('DELETE FROM login_failures WHERE email = ?', [$email]);
respond(['success' => 1, 'token' => create_session($user['id']), 'user' => public_user($user)]);
