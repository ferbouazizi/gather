<?php
// POST - ends the current session on the server.
require __DIR__ . '/../../src/bootstrap.php';
require_method('POST');
require_user();
q('DELETE FROM auth_tokens WHERE token_hash = ?', [hash('sha256', bearer_token())]);
respond(['success' => 1]);
