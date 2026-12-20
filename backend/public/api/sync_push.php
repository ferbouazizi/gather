<?php
// POST {operations:[{op_id, type, payload}]} -> {results:[{op_id, status, code, message}]}
// status: applied | conflict | rejected
require __DIR__ . '/../../src/bootstrap.php';
require __DIR__ . '/../../src/Operations.php';
require_method('POST');
$user = require_user();
$ops = json_body()['operations'] ?? null;
if (!is_array($ops) || count($ops) > 200) {
    throw new ApiError('invalid', 'Send between 0 and 200 operations.');
}
respond(['success' => 1, 'results' => Operations::run($user, $ops)]);
