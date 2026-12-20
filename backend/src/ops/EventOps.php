<?php
declare(strict_types=1);

class EventOps
{
    public static function save(array $u, array $p): void
    {
        $id = id_of($p, 'id');
        $org = id_of($p, 'org_id');
        if (Operations::isEdit($p)) {
            Access::requireEvent(['id' => $id, 'org_id' => $org], $u['id']);
        } else {
            Access::require($org, $u['id'], 'events.manage');
        }
        $image = optional_id($p, 'image_id');
        Operations::sameOrg('images', $image, $org);
        $start = integer($p, 'starts_at', 0, MAX_TIME);
        $data = ['title' => text($p, 'title', 100, true), 'description' => text($p, 'description', 2000),
            'location' => text($p, 'location', 160), 'latitude' => self::coordinate($p, 'latitude', 90),
            'longitude' => self::coordinate($p, 'longitude', 180), 'starts_at' => $start,
            'ends_at' => integer($p, 'ends_at', $start, MAX_TIME),
            'capacity' => optional_int($p, 'capacity', 1, 100000), 'image_id' => $image,
            'open_to_all' => empty($p['open_to_all']) ? 0 : 1];
        if (Operations::isEdit($p)) {
            Operations::sameOrg('events', $id, $org);
            $e = Operations::find('events', $id);
            Operations::checkVersion($e, $p);
            Operations::update('events', $id, $data);
            if ((int) $e['starts_at'] !== $start || $e['location'] !== $data['location']) {
                self::notifyRegistered($id, $org, 'event_changed', $u, $data['title']);
            }
            return;
        }
        Operations::insert('events', $data + ['id' => $id, 'org_id' => $org, 'created_by' => $u['id'], 'created_at' => time()]);
        q('INSERT INTO event_organizers VALUES (?,?,?)', [$id, $u['id'], time()]); // others can be added later
        Operations::notifyMembers($org, 'event_new', $u, $data['title'], $id);
    }

    private static function notifyRegistered(string $id, string $org, string $type, array $actor, string $title): void
    {
        foreach (rows('SELECT user_id FROM event_registrations WHERE event_id = ?', [$id]) as $r) {
            Operations::notify($r['user_id'], $org, $type, $actor, $title, $id);
        }
    }

    private static function coordinate(array $p, string $key, int $limit): ?float
    {
        $v = $p[$key] ?? null;
        if ($v !== null && (!(is_int($v) || is_float($v)) || abs($v) > $limit)) {
            throw new ApiError('invalid', "$key is out of range.");
        }
        return $v === null ? null : (float) $v;
    }

    /** Completing an event writes its result into Organization Memory. */
    public static function status(array $u, array $p): void
    {
        $e = Operations::find('events', id_of($p, 'id'));
        $status = one_of($p, 'status', ['planned', 'completed', 'cancelled']);
        Access::requireEvent($e, $u['id']);
        if ($e['status'] === $status) {
            return;
        }
        if ($status === 'completed' && (int) $e['starts_at'] > time()) {
            throw new ApiError('too_early', 'An event can only be completed after it has started.', 409);
        }
        q('UPDATE events SET status = ? WHERE id = ?', [$status, $e['id']]);
        if ($status === 'cancelled') {
            self::notifyRegistered($e['id'], $e['org_id'], 'event_cancelled', $u, $e['title']);
        }
        if ($status === 'completed'
            && !value("SELECT 1 FROM memory_entries WHERE event_id = ? AND auto_kind = 'event'", [$e['id']])) {
            $entry = Operations::remember($e['org_id'], $u, 'event', 'event', $e['title'], [
                'description' => $e['description'], 'occurred_at' => $e['starts_at'], 'event_id' => $e['id'],
                'image_id' => $e['image_id']]);
            self::refreshMemory($e['id']);
            q('INSERT IGNORE INTO memory_people SELECT ?, user_id FROM attendance WHERE event_id = ?', [$entry, $e['id']]);
        }
    }

    /** Keeps the numbers of the event's memory entry right if attendance is corrected later. */
    public static function refreshMemory(string $eventId): void
    {
        q("UPDATE memory_entries SET
             attendance_count = (SELECT COUNT(*) FROM attendance WHERE event_id = ?),
             tasks_done = (SELECT COUNT(*) FROM tasks WHERE event_id = ? AND status = 'done')
           WHERE event_id = ? AND auto_kind = 'event'", [$eventId, $eventId, $eventId]);
    }

    /** Adds or removes an organizer. Organizing is separate from attending (event.register). */
    public static function organizer(array $u, array $p): void
    {
        $e = Operations::find('events', id_of($p, 'event_id'));
        $user = id_of($p, 'user_id');
        Access::requireEvent($e, $u['id']);
        if (empty($p['organizer'])) {
            q('DELETE FROM event_organizers WHERE event_id = ? AND user_id = ?', [$e['id'], $user]);
            return;
        }
        Access::requireMember($e['org_id'], $user);
        if (q('INSERT IGNORE INTO event_organizers VALUES (?,?,?)', [$e['id'], $user, time()])->rowCount() > 0) {
            Operations::notify($user, $e['org_id'], 'event_organizer', $u, $e['title'], $e['id']);
        }
    }

    /** Members, or any student when the event is open to all (a private organization stays private). */
    private static function mayRegister(array $e, string $userId): bool
    {
        return Access::isActive($e['org_id'], $userId) || ((int) $e['open_to_all'] === 1
            && value('SELECT visibility FROM organizations WHERE id = ?', [$e['org_id']]) !== 'private');
    }

    public static function register(array $u, array $p): void
    {
        // find() locks the event row, so two people cannot both take the last seat.
        $e = Operations::find('events', id_of($p, 'event_id'));
        $already = (bool) value('SELECT 1 FROM event_registrations WHERE event_id = ? AND user_id = ?', [$e['id'], $u['id']]);
        if (!$already && !self::mayRegister($e, $u['id'])) {
            throw new ApiError('forbidden', 'This event is reserved for the members of the organization.', 403);
        }
        if ($e['status'] !== 'planned' || (int) $e['ends_at'] < time()) {
            throw new ApiError('event_closed', 'Registration for this event is closed.', 409);
        }
        if (empty($p['registered'])) {
            q('DELETE FROM event_registrations WHERE event_id = ? AND user_id = ?', [$e['id'], $u['id']]);
            return;
        }
        if ($already) {
            return;
        }
        $count = (int) value('SELECT COUNT(*) FROM event_registrations WHERE event_id = ?', [$e['id']]);
        if ($e['capacity'] !== null && $count >= (int) $e['capacity']) {
            throw new ApiError('event_full', 'This event is full.', 409);
        }
        q('INSERT INTO event_registrations VALUES (?,?,?)', [$e['id'], $u['id'], time()]);
    }

    public static function attendance(array $u, array $p): void
    {
        $e = Operations::find('events', id_of($p, 'event_id'));
        $user = id_of($p, 'user_id');
        Access::requireEvent($e, $u['id'], 'attendance.record');
        if (empty($p['attended'])) {
            q('DELETE FROM attendance WHERE event_id = ? AND user_id = ?', [$e['id'], $user]);
        } else {
            if (!value('SELECT 1 FROM event_registrations WHERE event_id = ? AND user_id = ?', [$e['id'], $user])) {
                throw new ApiError('not_registered', 'This person is not registered for the event.', 409);
            }
            q('INSERT IGNORE INTO attendance VALUES (?,?,?,?)', [$e['id'], $user, $u['id'], time()]);
        }
        self::refreshMemory($e['id']);
    }
}
