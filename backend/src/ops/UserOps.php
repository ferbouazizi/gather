<?php
declare(strict_types=1);

class UserOps
{
    public static function profile(array $u, array $p): void
    {
        Operations::checkVersion(Operations::find('users', $u['id']), $p);
        Operations::update('users', $u['id'], ['full_name' => text($p, 'full_name', 80, true),
            'university' => text($p, 'university', 120), 'bio' => text($p, 'bio', 500)]);
    }

    /**
     * Sets or removes (no id) one's OWN profile picture: the account always comes from the session.
     * Not part of "version": changing a picture never conflicts with editing the text of the profile.
     */
    public static function avatar(array $u, array $p): void
    {
        $image = optional_id($p, 'avatar_id');
        if ($image !== null && !value('SELECT 1 FROM images WHERE id = ? AND org_id IS NULL AND uploaded_by = ?', [$image, $u['id']])) {
            throw new ApiError('forbidden', 'This picture is not one of your profile pictures.', 403);
        }
        q('UPDATE users SET avatar_id = ? WHERE id = ?', [$image, $u['id']]);
        // The previous pictures are no longer used by anybody.
        foreach (rows('SELECT id FROM images WHERE org_id IS NULL AND uploaded_by = ? AND NOT id <=> ?', [$u['id'], $image]) as $old) {
            q('DELETE FROM images WHERE id = ?', [$old['id']]);
            if (is_file(image_file($old['id']))) {
                unlink(image_file($old['id']));
            }
        }
    }

    public static function preferences(array $u, array $p): void
    {
        q('UPDATE user_preferences SET notify_tasks = ?, notify_events = ?, notify_announcements = ?, reminder_hours = ?
           WHERE user_id = ?', [integer($p, 'notify_tasks', 0, 1), integer($p, 'notify_events', 0, 1),
            integer($p, 'notify_announcements', 0, 1), integer($p, 'reminder_hours', 1, 168), $u['id']]);
    }

    /** With an id: that notification. Without: all of them. */
    public static function readNotifications(array $u, array $p): void
    {
        $id = optional_id($p, 'id');
        if ($id === null) {
            q('UPDATE notifications SET is_read = 1 WHERE user_id = ?', [$u['id']]);
        } else {
            q('UPDATE notifications SET is_read = 1 WHERE user_id = ? AND id = ?', [$u['id'], $id]);
        }
    }
}
