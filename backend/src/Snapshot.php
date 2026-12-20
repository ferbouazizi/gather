<?php
declare(strict_types=1);

/**
 * Everything ONE user is allowed to see, table by table. The phone copies it into SQLite.
 * Sending the complete picture (not only the differences) also makes deletions and lost
 * permissions disappear from the phone; the volume is small for student organizations.
 */
class Snapshot
{
    public static function of(array $u): array
    {
        $me = $u['id'];
        // Only active memberships give access to an organization's content.
        $mine = "SELECT org_id FROM memberships WHERE user_id = ? AND status = 'active'";
        // Organizations where this user manages members: they also see requests and invitations.
        $managed = "SELECT x.org_id FROM memberships x JOIN role_permissions rp ON rp.role_id = x.role_id
            WHERE x.user_id = ? AND x.status = 'active' AND rp.permission_id = 'members.manage'";
        $s = [];
        $s['role_permissions'] = rows('SELECT role_id, permission_id FROM role_permissions');
        $s['preferences'] = rows('SELECT user_id, notify_tasks, notify_events, notify_announcements, reminder_hours
            FROM user_preferences WHERE user_id = ?', [$me]);

        // Events of my organizations + events open to every student + events I registered for as a guest.
        // Somebody who left an organization no longer sees its closed events, even with an old registration.
        $events = "SELECT e.id FROM events e JOIN organizations o ON o.id = e.org_id WHERE e.org_id IN ($mine)
            OR (e.open_to_all = 1 AND o.visibility <> 'private' AND e.status = 'planned' AND e.ends_at > ?)
            OR (e.id IN (SELECT event_id FROM event_registrations WHERE user_id = ?) AND (e.open_to_all = 1
                OR e.org_id NOT IN (SELECT org_id FROM memberships WHERE user_id = ? AND status = 'left')))";
        $see = [$me, time(), $me, $me];

        // My organizations + those I can discover. The code is only shown to member managers.
        $s['organizations'] = rows("SELECT o.id, o.name, o.tagline, o.description, o.category, o.university, o.visibility,
              o.version, o.created_at,
              (SELECT COUNT(*) FROM memberships x WHERE x.org_id = o.id AND x.status = 'active') AS member_count,
              IF(o.id IN ($managed), o.invite_code, NULL) AS invite_code
            FROM organizations o LEFT JOIN memberships m ON m.org_id = o.id AND m.user_id = ?
            WHERE o.visibility <> 'private' OR m.status IN ('active','invited')", [$me, $me]);

        $s['memberships'] = rows("SELECT id, org_id, user_id, role_id, status, joined_at, created_at FROM memberships
            WHERE user_id = ? OR (org_id IN ($mine) AND status IN ('active','left'))
               OR (org_id IN ($managed) AND status IN ('pending','invited'))", [$me, $me, $me]);

        // People: complete profile for the members (and requests) above; no e-mail for a guest registered
        // to one of our events; only a name for a former member.
        $member = "SELECT user_id FROM memberships WHERE (org_id IN ($mine) AND status = 'active')
            OR (org_id IN ($managed) AND status IN ('pending','invited'))";
        $guest = "SELECT r.user_id FROM event_registrations r JOIN events e ON e.id = r.event_id WHERE e.org_id IN ($mine)";
        $former = "SELECT user_id FROM memberships WHERE org_id IN ($mine) AND status = 'left'";
        $s['people'] = rows("SELECT u.id, u.full_name, u.version,
              IF(k.level = 3, u.email, '') AS email, IF(k.level = 3, u.bio, '') AS bio,
              IF(k.level >= 2, u.university, '') AS university, IF(k.level >= 2, u.avatar_id, NULL) AS avatar_id
            FROM users u JOIN (SELECT user_id, MAX(level) AS level FROM (
                SELECT user_id, 3 AS level FROM ($member) x1 UNION ALL SELECT user_id, 2 FROM ($guest) x2
                UNION ALL SELECT user_id, 1 FROM ($former) x3) every_one GROUP BY user_id) k ON k.user_id = u.id
            WHERE u.id <> ?", [$me, $me, $me, $me, $me]);
        $s['people'][] = public_user($u);

        $s['committees'] = rows("SELECT id, org_id, name, description, leader_id, version, created_at
            FROM committees WHERE org_id IN ($mine)", [$me]);
        $s['committee_members'] = rows("SELECT cm.committee_id, cm.user_id FROM committee_members cm
            JOIN committees c ON c.id = cm.committee_id WHERE c.org_id IN ($mine)", [$me]);
        // A visitor of an open event does not receive the list of participants, only how many there are.
        $s['events'] = rows("SELECT e.id, e.org_id, e.title, e.description, e.location, e.latitude, e.longitude, e.starts_at,
              e.ends_at, e.capacity, e.open_to_all, e.status, e.image_id, e.version, e.created_at,
              IF(e.org_id IN ($mine), 0, (SELECT COUNT(*) FROM event_registrations r
                  WHERE r.event_id = e.id AND r.user_id <> ?)) AS other_registered
            FROM events e WHERE e.id IN ($events)", [$me, $me, ...$see]);
        $s['event_organizers'] = rows("SELECT x.event_id, x.user_id FROM event_organizers x
            JOIN events e ON e.id = x.event_id WHERE e.org_id IN ($mine)", [$me]);
        $s['event_registrations'] = rows("SELECT r.event_id, r.user_id, r.registered_at,
              EXISTS(SELECT 1 FROM attendance a WHERE a.event_id = r.event_id AND a.user_id = r.user_id) AS attended
            FROM event_registrations r JOIN events e ON e.id = r.event_id
            WHERE r.user_id = ? OR e.org_id IN ($mine)", [$me, $me]);
        $s['tasks'] = rows("SELECT id, org_id, committee_id, event_id, title, description, assignee_id, priority, status,
            due_at, completed_at, created_by, version, created_at FROM tasks WHERE org_id IN ($mine)", [$me]);
        $s['announcements'] = rows("SELECT id, org_id, author_id, title, body, important, version, created_at
            FROM announcements WHERE org_id IN ($mine)", [$me]);
        $s['memory_entries'] = rows("SELECT id, org_id, title, description, category, auto_kind, occurred_at, event_id,
            image_id, attendance_count, tasks_done, author_id, version, created_at
            FROM memory_entries WHERE org_id IN ($mine)", [$me]);
        $s['memory_people'] = rows("SELECT p.entry_id, p.user_id FROM memory_people p
            JOIN memory_entries e ON e.id = p.entry_id WHERE e.org_id IN ($mine)", [$me]);
        $s['resources'] = rows("SELECT id, org_id, title, url, description, category, added_by, version, created_at
            FROM resources WHERE org_id IN ($mine)", [$me]);
        $s['notifications'] = rows('SELECT id, org_id, type, actor, subject, target_id, is_read, created_at
            FROM notifications WHERE user_id = ? ORDER BY created_at DESC LIMIT 100', [$me]);
        return $s;
    }
}
