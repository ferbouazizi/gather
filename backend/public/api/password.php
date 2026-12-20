<?php
// POST {current, new} - changes the password and closes the other sessions.
require __DIR__ . '/../../src/bootstrap.php';
require_method('POST');
$user = require_user();
$p = json_body();
if (!is_string($p['current'] ?? null) || !password_verify($p['current'], $user['password_hash'])) {
    throw new ApiError('bad_current', 'The current password is wrong.', 403);
}
q('UPDATE users SET password_hash = ? WHERE id = ?',
    [password_hash(strong_password($p['new'] ?? null), PASSWORD_DEFAULT), $user['id']]);
q('DELETE FROM auth_tokens WHERE user_id = ? AND token_hash <> ?', [$user['id'], hash('sha256', bearer_token())]);
respond(['success' => 1]);
