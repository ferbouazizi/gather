<?php
// GET -> {server_time, user_id, tables:{...}} : everything this user may see.
require __DIR__ . '/../../src/bootstrap.php';
require __DIR__ . '/../../src/Snapshot.php';
require_method('GET');
db()->beginTransaction(); // one consistent picture of all tables
$user = require_user();
$tables = Snapshot::of($user);
db()->commit();
respond(['success' => 1, 'server_time' => time(), 'user_id' => $user['id'], 'tables' => $tables]);
