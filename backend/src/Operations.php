<?php
declare(strict_types=1);

require_once __DIR__ . '/ops/UserOps.php';
require_once __DIR__ . '/ops/OrgOps.php';
require_once __DIR__ . '/ops/EventOps.php';
require_once __DIR__ . '/ops/TaskOps.php';
require_once __DIR__ . '/ops/KnowledgeOps.php';

/**
 * Executes the actions queued by the phone.
 * Each action is one transaction: it is applied completely or not at all.
 */
class Operations
{
    /** action name => function(array $user, array $payload) */
    private const HANDLERS = [
        'profile.update' => [UserOps::class, 'profile'],
        'profile.avatar' => [UserOps::class, 'avatar'],
        'preferences.update' => [UserOps::class, 'preferences'],
        'notification.read' => [UserOps::class, 'readNotifications'],
        'org.save' => [OrgOps::class, 'save'],
        'org.new_code' => [OrgOps::class, 'newCode'],
        'membership.request' => [OrgOps::class, 'request'],
        'membership.leave' => [OrgOps::class, 'leave'],
        'membership.decide' => [OrgOps::class, 'decide'],
        'membership.invite' => [OrgOps::class, 'invite'],
        'membership.respond' => [OrgOps::class, 'respond'],
        'membership.role' => [OrgOps::class, 'setRole'],
        'membership.remove' => [OrgOps::class, 'remove'],
        'committee.save' => [OrgOps::class, 'saveCommittee'],
        'committee.delete' => [OrgOps::class, 'deleteCommittee'],
        'committee.member' => [OrgOps::class, 'committeeMember'],
        'event.save' => [EventOps::class, 'save'],
        'event.status' => [EventOps::class, 'status'],
        'event.organizer' => [EventOps::class, 'organizer'],
        'event.register' => [EventOps::class, 'register'],
        'event.attendance' => [EventOps::class, 'attendance'],
        'task.save' => [TaskOps::class, 'save'],
        'task.status' => [TaskOps::class, 'status'],
        'task.delete' => [TaskOps::class, 'delete'],
        'announcement.save' => [KnowledgeOps::class, 'saveAnnouncement'],
        'announcement.delete' => [KnowledgeOps::class, 'deleteAnnouncement'],
        'memory.save' => [KnowledgeOps::class, 'saveMemory'],
        'memory.delete' => [KnowledgeOps::class, 'deleteMemory'],
        'resource.save' => [KnowledgeOps::class, 'saveResource'],
        'resource.delete' => [KnowledgeOps::class, 'deleteResource'],
    ];

    public static function run(array $user, array $ops): array
    {
        $results = [];
        $failed = []; // rows whose earlier edit failed: later edits must not jump over it
        foreach ($ops as $op) {
            $op = is_array($op) ? $op : [];
            $opId = id_of($op, 'op_id');
            $payload = is_array($op['payload'] ?? null) ? $op['payload'] : [];
            $entity = is_string($payload['id'] ?? null) ? $payload['id'] : '';
            $error = null;
            begin_write();
            try {
                if (!value('SELECT 1 FROM processed_operations WHERE op_id = ?', [$opId])) {
                    if (isset($failed[$entity])) {
                        throw new ApiError('conflict', 'An earlier change to this item was not accepted.', 409);
                    }
                    $handler = self::HANDLERS[$op['type'] ?? ''] ?? null;
                    if ($handler === null) {
                        throw new ApiError('invalid', 'Unknown action.');
                    }
                    $handler($user, $payload);
                    q('INSERT INTO processed_operations VALUES (?,?,?)', [$opId, $user['id'], time()]);
                }
                db()->commit();
            } catch (ApiError $e) {
                db()->rollBack();
                $error = $e;
            } catch (PDOException $e) {
                db()->rollBack();
                if ($e->getCode() !== '23000') { // not a constraint problem: real fault, the phone keeps its queue
                    throw $e;
                }
                $error = new ApiError('duplicate', 'This already exists, or refers to something that no longer exists.');
            }
            if ($error !== null && $entity !== '') {
                $failed[$entity] = true;
            }
            $results[] = [
                'op_id' => $opId,
                'status' => $error === null ? 'applied' : ($error->errorCode === 'conflict' ? 'conflict' : 'rejected'),
                'code' => $error->errorCode ?? '',
                'message' => $error === null ? '' : $error->getMessage(),
            ];
        }
        return $results;
    }

    // ---- Helpers shared by the handlers ---------------------------------------

    /** Conflict rule: the edit must start from the version the server holds now. */
    public static function checkVersion(array $row, array $p): void
    {
        if (($p['base_version'] ?? 0) !== (int) $row['version']) {
            throw new ApiError('conflict', 'Someone else changed this item first.', 409);
        }
    }

    public static function isEdit(array $p): bool
    {
        return ($p['base_version'] ?? 0) > 0;
    }

    /** Reads and locks one row. The table name is always a constant from our own code. */
    public static function find(string $table, string $id): array
    {
        $r = row("SELECT * FROM $table WHERE id = ? FOR UPDATE", [$id]);
        if (!$r) {
            throw new ApiError('missing', 'This item no longer exists.', 404);
        }
        return $r;
    }

    /** Stops someone from mixing items of two organizations. */
    public static function sameOrg(string $table, ?string $id, string $orgId): void
    {
        if ($id !== null && self::find($table, $id)['org_id'] !== $orgId) {
            throw new ApiError('invalid', 'This item belongs to another organization.');
        }
    }

    public static function insert(string $table, array $data): void
    {
        $cols = implode(',', array_keys($data));
        $marks = implode(',', array_fill(0, count($data), '?'));
        q("INSERT INTO $table ($cols) VALUES ($marks)", array_values($data));
    }

    /** Updates an editable row and increments its version. */
    public static function update(string $table, string $id, array $data): void
    {
        $set = implode(',', array_map(fn($c) => "$c = ?", array_keys($data)));
        q("UPDATE $table SET $set, version = version + 1 WHERE id = ?", [...array_values($data), $id]);
    }

    public static function notify(string $userId, ?string $orgId, string $type, array $actor,
                                  string $subject, ?string $target = null): void
    {
        if ($userId === $actor['id']) {
            return; // nobody needs a notification about their own action
        }
        self::insert('notifications', ['id' => uuid(), 'user_id' => $userId, 'org_id' => $orgId, 'type' => $type,
            'actor' => $actor['full_name'], 'subject' => $subject, 'target_id' => $target, 'created_at' => time()]);
    }

    public static function notifyMembers(string $orgId, string $type, array $actor, string $subject, ?string $target): void
    {
        foreach (rows("SELECT user_id FROM memberships WHERE org_id = ? AND status = 'active'", [$orgId]) as $m) {
            self::notify($m['user_id'], $orgId, $type, $actor, $subject, $target);
        }
    }

    /** Organization Memory entry written by GATHER itself. Returns its id. */
    public static function remember(string $orgId, array $actor, string $kind, string $category,
                                    string $title, array $extra = []): string
    {
        $id = uuid();
        self::insert('memory_entries', $extra + ['id' => $id, 'org_id' => $orgId, 'title' => $title,
            'category' => $category, 'auto_kind' => $kind, 'occurred_at' => time(),
            'author_id' => $actor['id'], 'created_at' => time()]);
        return $id;
    }
}
