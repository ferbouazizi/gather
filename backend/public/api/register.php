<?php
// POST {full_name, email, password, university} -> {token, user}
require __DIR__ . '/../../src/bootstrap.php';
require_method('POST');
$p = json_body();
$name = text($p, 'full_name', 80, true);
$email = strtolower(text($p, 'email', 190, true));
$university = text($p, 'university', 120);
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    throw new ApiError('bad_email', 'This e-mail address is not valid.');
}
$hash = password_hash(strong_password($p['password'] ?? null), PASSWORD_DEFAULT);
if (value('SELECT 1 FROM users WHERE email = ?', [$email])) {
    throw new ApiError('email_taken', 'An account already uses this e-mail.', 409);
}
$id = uuid();
db()->beginTransaction();
q('INSERT INTO users (id, full_name, email, password_hash, university, created_at) VALUES (?,?,?,?,?,?)',
    [$id, $name, $email, $hash, $university, time()]);
q('INSERT INTO user_preferences (user_id) VALUES (?)', [$id]);
$token = create_session($id);
db()->commit();
respond(['success' => 1, 'token' => $token, 'user' => public_user(row('SELECT * FROM users WHERE id = ?', [$id]))], 201);
