package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Committee;
import com.gather.app.data.Event;
import com.gather.app.data.Member;
import com.gather.app.data.TableCommittees;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.util.Dates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TaskEditActivity extends BaseActivity {
    private Task task;
    private Form.Choice<Committee> committee;
    private Form.Choice<Event> event;
    private Form.Choice<Member> assignee;
    private Form.Choice<Integer> priority;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean creating = extra(Nav.ID) == null;
        if (!screen(R.layout.activity_task_edit, creating ? R.string.new_task : R.string.edit)) {
            return;
        }
        task = creating ? new Task() : TableTasks.find(db(), extra(Nav.ID));
        if (task == null) {
            finish();
            return;
        }
        if (creating) {
            task.orgId = extra(Nav.ORG);
            task.eventId = extra(Nav.EVENT);
            task.committeeId = extra(Nav.COMMITTEE);
        }
        ((EditText) findViewById(R.id.title)).setText(task.title);
        ((EditText) findViewById(R.id.description)).setText(task.description);

        // A leader may only choose a committee they lead. An organizer adds tasks to their own event, with or without
        // a committee they lead. An administrator chooses freely.
        boolean all = TableOrganizations.can(db(), me, task.orgId, "tasks.manage");
        Event own = task.eventId == null ? null : TableEvents.find(db(), me, task.eventId);
        boolean organizer = !all && own != null && own.iOrganize;
        List<Committee> committees = new ArrayList<>();
        if (all || organizer) {
            committees.add(null);
        }
        for (Committee c : TableCommittees.of(db(), task.orgId)) {
            if (all || me.equals(c.leaderId)) {
                committees.add(c);
            }
        }
        if (committees.isEmpty()) { // no longer a leader
            finish();
            return;
        }
        committee = new Form.Choice<>(findViewById(R.id.committee), committees, c -> c == null ? getString(R.string.none) : c.name);
        for (int i = 0; i < committees.size(); i++) {
            if (committees.get(i) != null && committees.get(i).id.equals(task.committeeId)) {
                committee.select(i);
            }
        }
        List<Event> events = new ArrayList<>();
        if (!organizer) {
            events.add(null);
        }
        for (Event e : TableEvents.list(db(), me, task.orgId)) {
            if (e.id.equals(task.eventId) || (!organizer && !e.isOver(Dates.now()))) {
                events.add(e);
            }
        }
        event = new Form.Choice<>(findViewById(R.id.event), events, e -> e == null ? getString(R.string.none) : e.title);
        for (int i = organizer ? 0 : 1; i < events.size(); i++) {
            if (events.get(i).id.equals(task.eventId)) {
                event.select(i);
            }
        }
        List<Member> people = new ArrayList<>();
        people.add(null);
        people.addAll(TableMembers.active(db(), task.orgId));
        assignee = new Form.Choice<>(findViewById(R.id.assignee), people, m -> m == null ? getString(R.string.unassigned) : m.name);
        for (int i = 1; i < people.size(); i++) {
            if (people.get(i).userId.equals(task.assigneeId)) {
                assignee.select(i);
            }
        }
        priority = new Form.Choice<>(findViewById(R.id.priority), Arrays.asList(3, 2, 1), p -> Labels.priority(this, p));
        priority.select(3 - task.priority);
        showDeadline();
        click(R.id.due, () -> Form.pickDate(this, task.dueAt == null ? Form.daysFromNow(3, 18) : task.dueAt, t ->
                Form.pickTime(this, t, t2 -> {
                    task.dueAt = t2;
                    showDeadline();
                })));
        click(R.id.save, this::save);
    }

    private void showDeadline() {
        ((Button) findViewById(R.id.due)).setText(task.dueAt == null ? getString(R.string.no_deadline)
                : getString(R.string.due_on, Dates.dayAndTime(this, task.dueAt)));
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        if (!Form.required(root, R.id.title, R.id.title_box)) {
            return;
        }
        task.title = Form.text(root, R.id.title);
        task.description = Form.text(root, R.id.description);
        task.committeeId = committee.value() == null ? null : committee.value().id;
        task.eventId = event.value() == null ? null : event.value().id;
        task.assigneeId = assignee.value() == null ? null : assignee.value().userId;
        task.priority = priority.value();
        saveAndClose(() -> actions.saveTask(task));
    }
}
