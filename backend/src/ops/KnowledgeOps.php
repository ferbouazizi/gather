<?php
declare(strict_types=1);

/** Announcements, Organization Memory and shared resources. */
class KnowledgeOps
{
    private const MEMORY_CATEGORIES = ['milestone', 'achievement', 'event', 'project', 'decision', 'leadership',
        'recruitment', 'committee'];

    /** Same create-or-edit logic for the three kinds of item. Returns true when created. */
    private static function upsert(string $table, array $u, array $p, string $permission, string $author, array $data): bool
    {
        $id = id_of($p, 'id');
        $org = id_of($p, 'org_id');
        Access::require($org, $u['id'], $permission);
        if (Operations::isEdit($p)) {
            Operations::sameOrg($table, $id, $org);
            Operations::checkVersion(Operations::find($table, $id), $p);
            Operations::update($table, $id, $data);
            return false;
        }
        Operations::insert($table, $data + ['id' => $id, 'org_id' => $org, $author => $u['id'], 'created_at' => time()]);
        return true;
    }

    private static function remove(string $table, array $u, array $p, string $permission): void
    {
        $r = Operations::find($table, id_of($p, 'id'));
        Access::require($r['org_id'], $u['id'], $permission);
        q("DELETE FROM $table WHERE id = ?", [$r['id']]);
    }

    public static function saveAnnouncement(array $u, array $p): void
    {
        $data = ['title' => text($p, 'title', 120, true), 'body' => text($p, 'body', 4000, true),
            'important' => integer($p, 'important', 0, 1)];
        if (self::upsert('announcements', $u, $p, 'announcements.publish', 'author_id', $data)) {
            Operations::notifyMembers($p['org_id'], 'announcement', $u, $data['title'], $p['id']);
        }
    }

    public static function deleteAnnouncement(array $u, array $p): void
    {
        self::remove('announcements', $u, $p, 'announcements.publish');
    }

    public static function saveMemory(array $u, array $p): void
    {
        $org = id_of($p, 'org_id');
        $event = optional_id($p, 'event_id');
        $image = optional_id($p, 'image_id');
        Operations::sameOrg('events', $event, $org);
        Operations::sameOrg('images', $image, $org);
        self::upsert('memory_entries', $u, $p, 'memory.write', 'author_id', [
            'title' => text($p, 'title', 120, true), 'description' => text($p, 'description', 4000),
            'category' => one_of($p, 'category', self::MEMORY_CATEGORIES),
            'occurred_at' => integer($p, 'occurred_at', 0, MAX_TIME), 'event_id' => $event, 'image_id' => $image]);
        $people = is_array($p['people'] ?? null) ? $p['people'] : [];
        q('DELETE FROM memory_people WHERE entry_id = ?', [$p['id']]);
        foreach (array_keys($people) as $i) {
            $user = id_of($people, $i);
            if (!Access::membership($org, $user)) { // former members are allowed: this is history
                throw new ApiError('invalid', 'Only people of this organization can be mentioned.');
            }
            q('INSERT IGNORE INTO memory_people VALUES (?,?)', [$p['id'], $user]);
        }
    }

    /** Entries written by GATHER are the official record: they can be completed, not erased. */
    public static function deleteMemory(array $u, array $p): void
    {
        $r = Operations::find('memory_entries', id_of($p, 'id'));
        if ($r['auto_kind'] !== null) {
            throw new ApiError('protected', 'Automatic history entries cannot be deleted.', 403);
        }
        // A leader may only delete what they wrote; an administrator may delete any manual entry.
        self::remove('memory_entries', $u, $p, $r['author_id'] === $u['id'] ? 'memory.write' : 'org.manage');
    }

    public static function saveResource(array $u, array $p): void
    {
        $url = text($p, 'url', 500, true);
        if (!filter_var($url, FILTER_VALIDATE_URL) || !preg_match('~^https?://~i', $url)) {
            throw new ApiError('bad_url', 'The link must start with http:// or https://');
        }
        self::upsert('resources', $u, $p, 'resources.write', 'added_by', [
            'title' => text($p, 'title', 120, true), 'url' => $url, 'description' => text($p, 'description', 500),
            'category' => one_of($p, 'category', ['document', 'template', 'design', 'finance', 'contact', 'other'])]);
    }

    public static function deleteResource(array $u, array $p): void
    {
        self::remove('resources', $u, $p, 'resources.write');
    }
}
