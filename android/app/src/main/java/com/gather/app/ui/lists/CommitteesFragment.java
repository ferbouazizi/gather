package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Committee;
import com.gather.app.data.TableCommittees;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.CommitteeActivity;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.List;

public class CommitteesFragment extends ListScreen<Committee> {
    @Override
    protected int title() { return R.string.committees; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Committee> load(SQLiteDatabase db, String me, String org) { return TableCommittees.of(db, org); }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_name, R.string.sort_members}; }

    @Override
    protected Comparator<Committee> order(int s) {
        return s == 0 ? Comparator.comparing(c -> c.name.toLowerCase()) : Comparator.comparingInt(c -> -c.memberCount);
    }

    @Override
    protected void bind(View row, Committee c, int position) {
        String leader = c.leaderName == null ? getString(R.string.no_leader) : getString(R.string.led_by, c.leaderName);
        Rows.item(row, R.drawable.ic_committee, c.name, leader + "\n"
                + getResources().getQuantityString(R.plurals.members_count, c.memberCount, c.memberCount) + " · "
                + getResources().getQuantityString(R.plurals.open_tasks, c.openTasks, c.openTasks), null);
    }

    @Override
    protected boolean matches(Committee c, String s) { return Rules.contains(s, c.name, c.description, c.leaderName); }

    @Override
    protected String idOf(Committee c) { return c.id; }

    @Override
    protected void open(Committee c) { startActivity(Nav.committee(requireContext(), c.id)); }

    @Override
    protected int emptyText() { return R.string.empty_committees; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) {
        return TableOrganizations.can(db, me, org, "committees.manage") ? R.string.new_committee : 0;
    }

    @Override
    protected void add() {
        Committee c = new Committee();
        c.orgId = org();
        CommitteeActivity.edit(activity(), db(), c);
    }
}
