<?php
declare(strict_types=1);

/** Organizations, memberships, roles and committees. */
class OrgOps
{
    private const CATEGORIES = ['tech', 'culture', 'sport', 'social', 'business', 'science', 'education', 'other'];

    public static function save(array $u, array $p): void
    {
        $id = id_of($p, 'id');
        $data = ['name' => text($p, 'name', 80, true), 'tagline' => text($p, 'tagline', 140),
            'description' => text($p, 'description', 2000), 'category' => one_of($p, 'category', self::CATEGORIES),
            'university' => text($p, 'university', 120),
            'visibility' => one_of($p, 'visibility', ['public', 'private', 'hybrid'])];
        if (Operations::isEdit($p)) {
            Access::require($id, $u['id'], 'org.manage');
            Operations::checkVersion(Operations::find('organizations', $id), $p);
            Operations::update('organizations', $id, $data);
            return;
        }
        Operations::insert('organizations', $data + ['id' => $id, 'invite_code' => self::code(),
            'created_by' => $u['id'], 'created_at' => time()]);
        // The creator becomes administrator of THIS organization only.
        Operations::insert('memberships', ['id' => uuid(), 'org_id' => $id, 'user_id' => $u['id'], 'role_id' => 'admin',
            'status' => 'active', 'joined_at' => time(), 'created_at' => time()]);
        Operations::remember($id, $u, 'founded', 'milestone', $data['name']);
    }

    /** 8 characters without look-alikes (0/O, 1/I/L). */
    private static function code(): string
    {
        $alphabet = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';
        do {
            $code = '';
            for ($i = 0; $i < 8; $i++) {
                $code .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            }
        } while (value('SELECT 1 FROM organizations WHERE invite_code = ?', [$code]));
        return $code;
    }

    public static function newCode(array $u, array $p): void
    {
        $org = id_of($p, 'org_id');
        Access::require($org, $u['id'], 'org.manage');
        q('UPDATE organizations SET invite_code = ? WHERE id = ?', [self::code(), $org]);
    }

    // ---- Memberships ------------------------------------------------------------

    /** Creates the membership, or reuses the old row of somebody who comes back. */
    private static function setMembership(string $org, string $user, string $status): void
    {
        q("INSERT INTO memberships (id, org_id, user_id, role_id, status, joined_at, created_at)
           VALUES (?,?,?,'member',?,?,?)
           ON DUPLICATE KEY UPDATE role_id = 'member', status = VALUES(status), joined_at = VALUES(joined_at),
                                   created_at = VALUES(created_at)",
            [uuid(), $org, $user, $status, $status === 'active' ? time() : null, time()]);
    }

    private static function status(string $org, string $user): string
    {
        return Access::membership($org, $user)['status'] ?? 'none';
    }

    private static function notifyManagers(array $org, string $type, array $actor): void
    {
        foreach (rows("SELECT m.user_id FROM memberships m JOIN role_permissions rp ON rp.role_id = m.role_id
            WHERE m.org_id = ? AND m.status = 'active' AND rp.permission_id = 'members.manage'", [$org['id']]) as $m) {
            Operations::notify($m['user_id'], $org['id'], $type, $actor, $org['name'], $org['id']);
        }
    }

    public static function request(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        $status = self::status($org['id'], $u['id']);
        if ($status === 'active' || $status === 'pending') {
            return; // already done: nothing to duplicate
        }
        if ($org['visibility'] !== 'public') {
            throw new ApiError('invite_only', 'This organization accepts members by invitation only.', 403);
        }
        self::setMembership($org['id'], $u['id'], 'pending');
        self::notifyManagers($org, 'request', $u);
    }

    /** Used by the online endpoint join.php. Returns the organization id. */
    public static function joinByCode(array $u, string $code): string
    {
        $org = row('SELECT * FROM organizations WHERE invite_code = ?', [strtoupper($code)]);
        if (!$org) {
            throw new ApiError('bad_code', 'This invitation code is not valid.', 404);
        }
        if (self::status($org['id'], $u['id']) !== 'active') {
            self::setMembership($org['id'], $u['id'], 'active');
            self::notifyManagers($org, 'joined', $u);
        }
        return $org['id'];
    }

    /** Leave, or cancel one's own pending request. */
    public static function leave(array $u, array $p): void
    {
        $org = id_of($p, 'org_id');
        self::keepOneAdmin($org, $u['id']);
        self::detach($org, $u['id']);
    }

    /** An organization must never end up without an administrator. */
    private static function keepOneAdmin(string $org, string $user): void
    {
        $admins = array_column(rows("SELECT user_id FROM memberships WHERE org_id = ? AND role_id = 'admin'
            AND status = 'active' FOR UPDATE", [$org]), 'user_id');
        if ($admins === [$user]) {
            throw new ApiError('last_admin', 'Name another administrator first.', 409);
        }
    }

    /** The person leaves, but history (tasks done, attendance, memory) stays. */
    private static function detach(string $org, string $user): void
    {
        q("UPDATE memberships SET status = IF(status = 'active', 'left', 'rejected'), role_id = 'member'
           WHERE org_id = ? AND user_id = ?", [$org, $user]);
        q('UPDATE committees SET leader_id = NULL WHERE org_id = ? AND leader_id = ?', [$org, $user]);
        q('DELETE cm FROM committee_members cm JOIN committees c ON c.id = cm.committee_id
           WHERE c.org_id = ? AND cm.user_id = ?', [$org, $user]);
        q("UPDATE tasks SET assignee_id = NULL WHERE org_id = ? AND assignee_id = ? AND status <> 'done'", [$org, $user]);
    }

    public static function decide(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        $user = id_of($p, 'user_id');
        Access::require($org['id'], $u['id'], 'members.manage');
        if (self::status($org['id'], $user) !== 'pending') {
            throw new ApiError('handled', 'This request was already handled.', 409);
        }
        $ok = !empty($p['approve']);
        self::setMembership($org['id'], $user, $ok ? 'active' : 'rejected');
        Operations::notify($user, $org['id'], $ok ? 'approved' : 'rejected', $u, $org['name'], $org['id']);
    }

    public static function invite(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        Access::require($org['id'], $u['id'], 'members.manage');
        $user = value('SELECT id FROM users WHERE email = ?', [strtolower(text($p, 'email', 190, true))]);
        if (!$user) {
            throw new ApiError('no_account', 'No GATHER account uses this e-mail. Share the invitation code instead.', 404);
        }
        $status = self::status($org['id'], $user);
        if ($status === 'active') {
            throw new ApiError('already_member', 'This person is already a member.', 409);
        }
        if ($status === 'invited') {
            return;
        }
        // Inviting somebody who already asked to join simply accepts the request.
        self::setMembership($org['id'], $user, $status === 'pending' ? 'active' : 'invited');
        Operations::notify($user, $org['id'], $status === 'pending' ? 'approved' : 'invited', $u, $org['name'], $org['id']);
    }

    public static function respond(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        if (self::status($org['id'], $u['id']) !== 'invited') {
            throw new ApiError('handled', 'This invitation is no longer valid.', 409);
        }
        $ok = !empty($p['accept']);
        self::setMembership($org['id'], $u['id'], $ok ? 'active' : 'rejected');
        if ($ok) {
            self::notifyManagers($org, 'joined', $u);
        }
    }

    public static function setRole(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        $user = id_of($p, 'user_id');
        $role = text($p, 'role_id', 20, true);
        Access::require($org['id'], $u['id'], 'roles.assign');
        $m = Access::membership($org['id'], $user);
        if (!$m || $m['status'] !== 'active' || !value('SELECT 1 FROM roles WHERE id = ?', [$role])) {
            throw new ApiError('missing', 'This member or role does not exist.', 404);
        }
        if ($m['role_id'] === $role) {
            return;
        }
        if ($m['role_id'] === 'admin') {
            self::keepOneAdmin($org['id'], $user);
        }
        q('UPDATE memberships SET role_id = ? WHERE id = ?', [$role, $m['id']]);
        if ($role === 'member') { // a plain member cannot keep leading a committee
            q('UPDATE committees SET leader_id = NULL WHERE org_id = ? AND leader_id = ?', [$org['id'], $user]);
        }
        if ($role === 'admin') { // a leadership transition belongs to the organization's history
            $name = value('SELECT full_name FROM users WHERE id = ?', [$user]);
            $entry = Operations::remember($org['id'], $u, 'leadership', 'leadership', $name);
            q('INSERT INTO memory_people VALUES (?,?)', [$entry, $user]);
        }
        Operations::notify($user, $org['id'], 'role_' . $role, $u, $org['name'], $org['id']);
    }

    /** Removes a member, or cancels an invitation. */
    public static function remove(array $u, array $p): void
    {
        $org = Operations::find('organizations', id_of($p, 'org_id'));
        $user = id_of($p, 'user_id');
        Access::require($org['id'], $u['id'], 'members.manage');
        $status = self::status($org['id'], $user);
        if ($status !== 'active' && $status !== 'invited') {
            return;
        }
        self::keepOneAdmin($org['id'], $user);
        self::detach($org['id'], $user);
        if ($status === 'active') {
            Operations::notify($user, null, 'removed', $u, $org['name']);
        }
    }

    // ---- Committees ---------------------------------------------------------------

    public static function saveCommittee(array $u, array $p): void
    {
        $id = id_of($p, 'id');
        $org = id_of($p, 'org_id');
        Access::require($org, $u['id'], 'committees.manage');
        $leader = optional_id($p, 'leader_id');
        if ($leader !== null) {
            Access::requireMember($org, $leader);
        }
        $data = ['name' => text($p, 'name', 60, true), 'description' => text($p, 'description', 500), 'leader_id' => $leader];
        $before = null;
        if (Operations::isEdit($p)) {
            Operations::sameOrg('committees', $id, $org);
            $c = Operations::find('committees', $id);
            Operations::checkVersion($c, $p);
            $before = $c['leader_id'];
            Operations::update('committees', $id, $data);
        } else {
            Operations::insert('committees', $data + ['id' => $id, 'org_id' => $org, 'created_at' => time()]);
            Operations::remember($org, $u, 'committee', 'committee', $data['name']);
        }
        if ($leader !== null && $leader !== $before) {
            // Leading a committee needs at least the "leader" role, and belonging to it.
            q("UPDATE memberships SET role_id = 'leader' WHERE org_id = ? AND user_id = ? AND role_id = 'member'", [$org, $leader]);
            q('INSERT IGNORE INTO committee_members VALUES (?,?)', [$id, $leader]);
            Operations::notify($leader, $org, 'committee_lead', $u, $data['name'], $id);
        }
    }

    public static function deleteCommittee(array $u, array $p): void
    {
        $c = Operations::find('committees', id_of($p, 'id'));
        Access::require($c['org_id'], $u['id'], 'committees.manage');
        q('DELETE FROM committees WHERE id = ?', [$c['id']]);
    }

    /** Admins manage every committee; a leader manages the members of their own. */
    public static function committeeMember(array $u, array $p): void
    {
        $c = Operations::find('committees', id_of($p, 'committee_id'));
        $user = id_of($p, 'user_id');
        if ($c['leader_id'] !== $u['id'] || !Access::isActive($c['org_id'], $u['id'])) {
            Access::require($c['org_id'], $u['id'], 'committees.manage');
        }
        if (empty($p['member'])) {
            if ($c['leader_id'] === $user) {
                throw new ApiError('is_leader', 'Choose another leader before removing this one.', 409);
            }
            q('DELETE FROM committee_members WHERE committee_id = ? AND user_id = ?', [$c['id'], $user]);
            return;
        }
        Access::requireMember($c['org_id'], $user);
        if (q('INSERT IGNORE INTO committee_members VALUES (?,?)', [$c['id'], $user])->rowCount() > 0) {
            Operations::notify($user, $c['org_id'], 'committee_added', $u, $c['name'], $c['id']);
        }
    }
}
