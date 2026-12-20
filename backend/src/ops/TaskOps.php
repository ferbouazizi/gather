<?php
declare(strict_types=1);

class TaskOps
{
    public static function save(array $u, array $p): void
    {
        $id = id_of($p, 'id');
        $org = id_of($p, 'org_id');
        $committee = optional_id($p, 'committee_id');
        $event = optional_id($p, 'event_id');
        $assignee = optional_id($p, 'assignee_id');
        Access::requireTask($org, $u['id'], $committee, $event);
        Operations::sameOrg('committees', $committee, $org);
        Operations::sameOrg('events', $event, $org);
        $data = ['title' => text($p, 'title', 120, true), 'description' => text($p, 'description', 2000),
            'committee_id' => $committee, 'event_id' => $event, 'assignee_id' => $assignee,
            'priority' => integer($p, 'priority', 1, 3), 'due_at' => optional_int($p, 'due_at', 0, MAX_TIME)];
        $before = null;
        if (Operations::isEdit($p)) {
            Operations::sameOrg('tasks', $id, $org);
            $t = Operations::find('tasks', $id);
            Access::requireTask($org, $u['id'], $t['committee_id'], $t['event_id']); // also where it comes from
            Operations::checkVersion($t, $p);
            $before = $t['assignee_id'];
        }
        if ($assignee !== null && $assignee !== $before) {
            Access::requireMember($org, $assignee);
        }
        if (Operations::isEdit($p)) {
            Operations::update('tasks', $id, $data);
        } else {
            Operations::insert('tasks', $data + ['id' => $id, 'org_id' => $org, 'created_by' => $u['id'], 'created_at' => time()]);
        }
        if ($assignee !== null && $assignee !== $before) {
            Operations::notify($assignee, $org, 'task_assigned', $u, $data['title'], $id);
        }
    }

    /** The assignee may always move their own task; the last status received wins. */
    public static function status(array $u, array $p): void
    {
        $t = Operations::find('tasks', id_of($p, 'id'));
        $status = one_of($p, 'status', ['todo', 'doing', 'done']);
        Access::requireMember($t['org_id'], $u['id']);
        if ($t['assignee_id'] !== $u['id']) {
            Access::requireTask($t['org_id'], $u['id'], $t['committee_id'], $t['event_id']);
        }
        if ($t['status'] === $status) {
            return;
        }
        q('UPDATE tasks SET status = ?, completed_at = ? WHERE id = ?', [$status, $status === 'done' ? time() : null, $t['id']]);
        if ($status === 'done') {
            Operations::notify($t['created_by'], $t['org_id'], 'task_done', $u, $t['title'], $t['id']);
        }
        if ($t['event_id'] !== null) {
            EventOps::refreshMemory($t['event_id']);
        }
    }

    public static function delete(array $u, array $p): void
    {
        $t = Operations::find('tasks', id_of($p, 'id'));
        Access::requireTask($t['org_id'], $u['id'], $t['committee_id'], $t['event_id']);
        q('DELETE FROM tasks WHERE id = ?', [$t['id']]);
    }
}
