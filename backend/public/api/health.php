<?php
// GET - "Is the server there, and does it reach its database?"
require __DIR__ . '/../../src/bootstrap.php';
require_method('GET');
value('SELECT 1');
respond(['success' => 1, 'app' => 'GATHER']);
