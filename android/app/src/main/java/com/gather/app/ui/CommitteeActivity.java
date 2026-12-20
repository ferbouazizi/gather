package com.gather.app.ui;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.gather.app.R;
import com.gather.app.data.Actions;
import com.gather.app.data.Committee;
import com.gather.app.data.Member;
import com.gather.app.data.TableCommittees;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.util.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CommitteeActivity extends BaseActivity {
    private Committee committee;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_committee, 0)) {
            return;
        }
        click(R.id.add_member, this::addMember);
        click(R.id.add_task, () -> startActivity(Nav.edit(this, TaskEditActivity.class, committee.orgId, null)
                .putExtra(Nav.COMMITTEE, committee.id)));
    }

    @Override
    protected void refresh() {
        committee = TableCommittees.find(db(), extra(Nav.ID));
        if (committee == null) {
            finish();
            return;
        }
        Committee c = committee;
        text(R.id.name, c.name);
        text(R.id.about, c.description);
        boolean admin = TableOrganizations.can(db(), me, c.orgId, "committees.manage");
        boolean manage = admin || me.equals(c.leaderId);
        show(R.id.add_member, manage);
        Task probe = new Task(); // "may I manage a task of this committee?"
        probe.orgId = c.orgId;
        probe.committeeId = c.id;
        show(R.id.add_task, TableTasks.canManage(db(), me, probe));
        bar().getMenu().clear();
        if (admin) {
            bar().getMenu().add(R.string.edit).setOnMenuItemClickListener(i -> {
                edit(this, db(), committee);
                return true;
            });
            bar().getMenu().add(R.string.delete).setOnMenuItemClickListener(i -> {
                confirm(R.string.delete, R.string.delete_committee_text, R.string.delete, () -> saveAndClose(() -> actions.deleteCommittee(c)));
                return true;
            });
        }
        LinearLayout people = findViewById(R.id.members);
        people.removeAllViews();
        for (Member m : TableMembers.ofCommittee(db(), c.id)) {
            boolean leader = m.userId.equals(c.leaderId);
            Rows.person(Rows.add(people, R.layout.row_item, manage && !leader ? () -> askRemove(m) : null), m, Rules.shortName(m.university),
                    leader ? getString(R.string.leader) : null);
        }
        if (people.getChildCount() == 0) {
            Rows.note(people, R.string.nobody_yet);
        }
        LinearLayout tasks = findViewById(R.id.tasks);
        tasks.removeAllViews();
        for (Task t : TableTasks.ofCommittee(db(), c.id)) {
            Rows.task(Rows.add(tasks, R.layout.row_task, () -> startActivity(Nav.task(this, t.id))), t, me.equals(t.assigneeId), false,
                    me.equals(t.assigneeId) || TableTasks.canManage(db(), me, t)
                            ? () -> act(() -> actions.setTaskStatus(t, t.isDone() ? "todo" : "done")) : null);
        }
        if (tasks.getChildCount() == 0) {
            Rows.note(tasks, R.string.no_tasks_yet);
        }
    }

    private void askRemove(Member m) {
        new MaterialAlertDialogBuilder(this).setTitle(m.name).setNegativeButton(R.string.close, null)
                .setPositiveButton(R.string.remove_from_committee, (d, w) -> act(() -> actions.setCommitteeMember(committee, m, false))).show();
    }

    private void addMember() {
        Set<String> already = new HashSet<>();
        for (Member m : TableMembers.ofCommittee(db(), committee.id)) {
            already.add(m.userId);
        }
        List<Member> others = new ArrayList<>();
        for (Member m : TableMembers.active(db(), committee.orgId)) {
            if (!already.contains(m.userId)) {
                others.add(m);
            }
        }
        if (others.isEmpty()) {
            message(getString(R.string.everybody_in));
            return;
        }
        String[] names = others.stream().map(m -> m.name).toArray(String[]::new);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.add_member)
                .setItems(names, (d, i) -> act(() -> actions.setCommitteeMember(committee, others.get(i), true))).show();
    }

    /** The same dialog creates (from the list) and edits (from this screen). */
    public static void edit(BaseActivity a, SQLiteDatabase db, Committee c) {
        View f = a.getLayoutInflater().inflate(R.layout.dialog_committee, null);
        ((EditText) f.findViewById(R.id.name)).setText(c.name);
        ((EditText) f.findViewById(R.id.description)).setText(c.description);
        List<Member> people = new ArrayList<>();
        people.add(null);
        people.addAll(TableMembers.active(db, c.orgId));
        Form.Choice<Member> leader = new Form.Choice<>(f.findViewById(R.id.leader), people,
                m -> m == null ? a.getString(R.string.no_leader) : m.name);
        for (int i = 1; i < people.size(); i++) {
            if (people.get(i).userId.equals(c.leaderId)) {
                leader.select(i);
            }
        }
        Dialogs.form(a, c.version == 0 ? R.string.new_committee : R.string.edit, f, R.string.save, () -> {
            if (!Form.required(f, R.id.name, R.id.name_box)) {
                return false;
            }
            c.name = Form.text(f, R.id.name);
            c.description = Form.text(f, R.id.description);
            c.leaderId = leader.value() == null ? null : leader.value().userId;
            a.act(() -> new Actions(a).saveCommittee(c));
            return true;
        });
    }
}
