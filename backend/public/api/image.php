<?php
// GET ?id=.. -> the picture, only for people allowed to see it (Access::canSeeImage).
require __DIR__ . '/../../src/bootstrap.php';
require_method('GET');
$user = require_user();
$img = row('SELECT * FROM images WHERE id = ?', [id_of($_GET, 'id')]);
$file = $img ? image_file($img['id']) : '';
if (!$img || !Access::canSeeImage($img, $user['id']) || !is_file($file)) {
    throw new ApiError('missing', 'Picture not found.', 404);
}
header('Content-Type: ' . $img['mime']);
header('X-Content-Type-Options: nosniff');
header('Content-Length: ' . filesize($file));
readfile($file);
