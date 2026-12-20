<?php
// POST ?id=..&org_id=.. with the picture as request body. Without org_id: a profile picture of the connected person. Sending the same id twice is harmless.
require __DIR__ . '/../../src/bootstrap.php';
require_method('POST');
$user = require_user();
$id = id_of($_GET, 'id');
$org = optional_id($_GET, 'org_id');
if (!value('SELECT 1 FROM images WHERE id = ?', [$id])) {
    // Leaders and administrators, or the organizer of an event (for its poster). Everybody for their own profile.
    if ($org !== null && !(Access::isActive($org, $user['id']) && value("SELECT 1 FROM event_organizers o JOIN events e ON e.id = o.event_id WHERE e.org_id = ?
            AND o.user_id = ? AND e.status = 'planned'", [$org, $user['id']]))) {
        Access::require($org, $user['id'], 'memory.write');
    }
    $limit = 5 * 1024 * 1024;
    $bytes = file_get_contents('php://input', false, null, 0, $limit + 1);
    if (strlen($bytes) > $limit) {
        throw new ApiError('image_big', 'The picture must be smaller than 5 MB.', 413);
    }
    // The type is read from the content itself, never trusted from the client.
    $mime = (new finfo(FILEINFO_MIME_TYPE))->buffer($bytes);
    if (!in_array($mime, ['image/jpeg', 'image/png', 'image/webp'], true)) {
        throw new ApiError('image_type', 'Only JPEG, PNG and WebP pictures are accepted.', 415);
    }
    // Stored outside the public folder, named by id: nobody can upload and run a script.
    if (file_put_contents(image_file($id), $bytes) === false) {
        throw new RuntimeException('Cannot write the picture');
    }
    q('INSERT INTO images VALUES (?,?,?,?,?)', [$id, $org, $user['id'], $mime, time()]);
}
respond(['success' => 1]);
