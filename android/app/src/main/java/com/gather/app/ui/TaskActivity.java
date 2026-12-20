package com.gather.app.ui;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.LinearLayout;

import com.gather.app.R;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.util.Dates;
import com.google.android.material.button.MaterialButtonToggleGroup;

public class TaskActivity extends BaseActivity {
    private Task task;
    private boolean drawing;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_task, 0)) {
            return;
        }
        ((MaterialButtonToggleGroup) findViewById(R.id.status)).addOnButtonCheckedListener((group, button, checked) -> {
            if (checked && !drawing) {
                String status = button == R.id.finished ? "done" : button == R.id.doing ? "doing" : "todo";
                act(() -> actions.setTaskStatus(task, status));
            }
        });
    }

    @Override
    protected void refresh() {
        task = TableTasks.find(db(), extra(Nav.ID));
        if (task == null) {
            finish();
            return;
        }
        Task t = task;
        boolean manage = TableTasks.canManage(db(), me, t);
        boolean mayMove = manage || me.equals(t.assigneeId);
        drawing = true; // selecting the button below is not an action of the user
        ((MaterialButtonToggleGroup) findViewById(R.id.status)).check(t.isDone() ? R.id.finished : "doing".equals(t.status) ? R.id.doing : R.id.todo);
        drawing = false;
        for (int id : new int[]{R.id.todo, R.id.doing, R.id.finished}) {
            findViewById(id).setEnabled(mayMove);
        }
        show(R.id.status_note, !mayMove);
        text(R.id.org, t.orgName);
        text(R.id.title, t.title);
        text(R.id.about, t.description);
        LinearLayout facts = findViewById(R.id.facts);
        facts.removeAllViews();
        Rows.section(facts, R.drawable.ic_profile, R.string.assignee, me.equals(t.assigneeId) ? getString(R.string.you)
                : t.assigneeName == null ? getString(R.string.unassigned) : t.assigneeName, null);
        Rows.section(facts, R.drawable.ic_events, R.string.deadline, t.dueAt == null ? getString(R.string.none)
                : Dates.dayAndTime(this, t.dueAt) + (t.isLate(Dates.now()) ? "\n" + getString(R.string.late) : ""), null);
        Rows.section(facts, R.drawable.ic_sort, R.string.priority, Labels.priority(this, t.priority), null);
        if (t.committeeName != null) {
            Rows.section(facts, R.drawable.ic_committee, R.string.committee, t.committeeName, () -> startActivity(Nav.committee(this, t.committeeId)));
        }
        if (t.eventTitle != null) {
            Rows.section(facts, R.drawable.ic_place, R.string.event, t.eventTitle, () -> startActivity(Nav.event(this, t.eventId)));
        }
        bar().getMenu().clear();
        if (manage) {
            MenuItem edit = bar().getMenu().add(R.string.edit);
            edit.setIcon(R.drawable.ic_edit).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            edit.setOnMenuItemClickListener(i -> {
                startActivity(Nav.edit(this, TaskEditActivity.class, t.orgId, t.id));
                return true;
            });
            MenuItem delete = bar().getMenu().add(R.string.delete);
            delete.setIcon(R.drawable.ic_delete).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            delete.setOnMenuItemClickListener(i -> {
                confirm(R.string.delete, R.string.delete_text, R.string.delete, () -> saveAndClose(() -> actions.deleteTask(t)));
                return true;
            });
        }
    }
}
