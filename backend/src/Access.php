<?php
declare(strict_types=1);

/** Organization-specific permissions, always checked on the server. */
class Access
{
    public static function membership(string $orgId, string $userId): ?array
    {
        return row('SELECT * FROM memberships WHERE org_id = ? AND user_id = ?', [$orgId, $userId]);
    }

    public static function isActive(string $orgId, ?string $userId): bool
    {
        return $userId !== null && (bool) value(
            "SELECT 1 FROM memberships WHERE org_id = ? AND user_id = ? AND status = 'active'", [$orgId, $userId]);
    }

    /** Does this user's role IN THIS ORGANIZATION hold the permission? */
    public static function can(string $orgId, string $userId, string $permission): bool
    {
        return (bool) value("SELECT 1 FROM memberships m JOIN role_permissions rp ON rp.role_id = m.role_id
            WHERE m.org_id = ? AND m.user_id = ? AND m.status = 'active' AND rp.permission_id = ?",
            [$orgId, $userId, $permission]);
    }

    public static function require(string $orgId, string $userId, string $permission): void
    {
        if (!self::can($orgId, $userId, $permission)) {
            throw new ApiError('forbidden', 'Your role does not allow this action.', 403);
        }
    }

    public static function requireMember(string $orgId, string $userId): void
    {
        if (!self::isActive($orgId, $userId)) {
            throw new ApiError('forbidden', 'This person is not an active member of the organization.', 403);
        }
    }

    public static function leads(?string $committeeId, string $userId): bool
    {
        return $committeeId !== null
            && (bool) value('SELECT 1 FROM committees WHERE id = ? AND leader_id = ?', [$committeeId, $userId]);
    }

    /** An active member of the organization who is listed as organizer of THIS event. */
    public static function organizes(string $orgId, ?string $eventId, string $userId): bool
    {
        return $eventId !== null && self::isActive($orgId, $userId) && (bool) value(
            'SELECT 1 FROM event_organizers o JOIN events e ON e.id = o.event_id
             WHERE e.id = ? AND e.org_id = ? AND o.user_id = ?', [$eventId, $orgId, $userId]);
    }

    /** An event is managed by the administrators of the organization and by its own organizers. */
    public static function requireEvent(array $event, string $userId, string $permission = 'events.manage'): void
    {
        if (!self::organizes($event['org_id'], $event['id'], $userId)) {
            self::require($event['org_id'], $userId, $permission);
        }
    }

    /** Pictures of an organization: its members, or everybody for the poster of an open event. Profile pictures: see below. */
    public static function canSeeImage(array $image, string $userId): bool
    {
        if ($image['org_id'] === null) {
            return $image['uploaded_by'] === $userId || self::canSeePerson($userId, $image['uploaded_by']);
        }
        return self::isActive($image['org_id'], $userId) || (bool) value(
            "SELECT 1 FROM events e JOIN organizations o ON o.id = e.org_id
             WHERE e.image_id = ? AND e.open_to_all = 1 AND o.visibility <> 'private'", [$image['id']]);
    }

    /** Same people as in Snapshot: members of my organizations, requests I manage, guests and organizers of our events. */
    private static function canSeePerson(string $me, string $other): bool
    {
        return (bool) value("SELECT 1 FROM memberships a JOIN memberships b ON b.org_id = a.org_id
              WHERE a.user_id = ? AND a.status = 'active' AND b.user_id = ? AND (b.status = 'active'
                OR (b.status IN ('pending','invited') AND EXISTS(SELECT 1 FROM role_permissions rp
                    WHERE rp.role_id = a.role_id AND rp.permission_id = 'members.manage')))", [$me, $other])
            || (bool) value("SELECT 1 FROM memberships a JOIN events e ON e.org_id = a.org_id
              JOIN event_registrations r ON r.event_id = e.id
              WHERE a.user_id = ? AND a.status = 'active' AND r.user_id = ?", [$me, $other]);
    }

    /** Admins manage every task; a committee leader those of a committee they lead; an organizer those of their event. */
    public static function requireTask(string $orgId, string $userId, ?string $committeeId, ?string $eventId = null): void
    {
        if (self::can($orgId, $userId, 'tasks.manage') || self::organizes($orgId, $eventId, $userId)) {
            return;
        }
        if (self::leads($committeeId, $userId) && self::can($orgId, $userId, 'tasks.committee')) {
            return;
        }
        throw new ApiError('forbidden', 'You can only manage tasks of a committee you lead or an event you organize.', 403);
    }
}
