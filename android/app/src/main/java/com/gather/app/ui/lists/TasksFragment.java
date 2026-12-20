package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.TableCommittees;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.ui.TaskEditActivity;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.List;

/** "My tasks" across organizations, or all tasks of one organization. */
public class TasksFragment extends ListScreen<Task> {
    private volatile boolean manageAll;
    /** Kept with the list: the session may close (logout) while the rows are still on the screen. */
    private volatile String owner = "";

    @Override
    protected int title() { return org() == null ? R.string.my_tasks : R.string.tasks; }

    @Override
    protected int rowLayout() { return R.layout.row_task; }

    @Override
    protected List<Task> load(SQLiteDatabase db, String me, String org) {
        owner = me;
        manageAll = org != null && TableOrganizations.can(db, me, org, "tasks.manage");
        return org == null ? TableTasks.assignedTo(db, me) : TableTasks.ofOrg(db, org);
    }

    @Override
    protected int[] filters() {
        return org() == null ? new int[]{R.string.all_of_tasks, R.string.current, R.string.late, R.string.done_tasks}
                : new int[]{R.string.all_of_tasks, R.string.current, R.string.late, R.string.done_tasks, R.string.mine};
    }

    @Override
    protected boolean passes(Task t, int f) {
        long now = Dates.now();
        switch (f) {
            case 0: return true;
            case 1: return t.isCurrent(now);
            case 2: return t.isLate(now);
            case 3: return t.isDone();
            default: return owner.equals(t.assigneeId);
        }
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_deadline, R.string.sort_priority, R.string.sort_name}; }

    @Override
    protected Comparator<Task> order(int s) {
        // What is finished goes to the end; the rest by deadline.
        Comparator<Task> byDate = Comparator.comparing(Task::isDone).thenComparingLong(t -> t.dueAt == null ? Long.MAX_VALUE : t.dueAt);
        return s == 0 ? byDate : s == 1 ? Comparator.<Task>comparingInt(t -> -t.priority).thenComparing(byDate)
                : Comparator.comparing(t -> t.title.toLowerCase());
    }

    @Override
    protected String subtitle(List<Task> items) {
        int open = (int) items.stream().filter(t -> !t.isDone()).count();
        return getResources().getQuantityString(R.plurals.open_tasks, open, open);
    }

    @Override
    protected void bind(View row, Task t, int position) {
        boolean mine = owner.equals(t.assigneeId);
        Rows.task(row, t, mine, org() == null, mine || manageAll
                ? () -> activity().act(() -> actions().setTaskStatus(t, t.isDone() ? "todo" : "done")) : null);
    }

    @Override
    protected boolean matches(Task t, String s) {
        return Rules.contains(s, t.title, t.description, t.assigneeName, t.committeeName, t.eventTitle, t.orgName);
    }

    @Override
    protected String idOf(Task t) { return t.id; }

    @Override
    protected void open(Task t) { startActivity(Nav.task(requireContext(), t.id)); }

    @Override
    protected int emptyText() { return R.string.empty_tasks; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) {
        return manageAll || (org != null && TableCommittees.leadsOne(db, me, org)
                && TableOrganizations.can(db, me, org, "tasks.committee")) ? R.string.new_task : 0;
    }

    @Override
    protected void add() { startActivity(Nav.edit(requireContext(), TaskEditActivity.class, org(), null)); }
}
