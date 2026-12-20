<?php
// POST {code} -> {org_id}. Online only: the phone cannot know whether a code is valid.
require __DIR__ . '/../../src/bootstrap.php';
require __DIR__ . '/../../src/Operations.php';
require_method('POST');
$user = require_user();
begin_write();
$org = OrgOps::joinByCode($user, text(json_body(), 'code', 20, true));
db()->commit();
respond(['success' => 1, 'org_id' => $org]);
