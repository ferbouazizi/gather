package com.gather.app.ui.lists;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Organization;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.Dialogs;
import com.gather.app.ui.Nav;
import com.gather.app.ui.OrgEditActivity;
import com.gather.app.ui.Rows;
import com.gather.app.ui.Section;
import com.gather.app.util.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** My organizations, then invitations and requests. */
public class OrgsFragment extends ListScreen<Organization> {
    @Override
    protected int title() { return R.string.my_orgs; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Organization> load(SQLiteDatabase db, String me, String org) {
        List<Organization> list = new ArrayList<>(TableOrganizations.waiting(db, me));
        list.addAll(TableOrganizations.mine(db, me));
        return list;
    }

    @Override
    protected int[] filters() { return new int[]{R.string.all, R.string.i_manage, R.string.waiting}; }

    @Override
    protected boolean passes(Organization o, int f) {
        return f == 0 || (f == 1 ? o.isMine() && "admin".equals(o.myRole) : !o.isMine());
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_name, R.string.sort_members}; }

    @Override
    protected Comparator<Organization> order(int s) {
        return s == 0 ? Comparator.comparing(o -> o.name.toLowerCase()) : Comparator.comparingInt(o -> -o.memberCount);
    }

    @Override
    protected void bind(View row, Organization o, int position) { Rows.organization(row, o); }

    @Override
    protected boolean matches(Organization o, String s) { return Rules.contains(s, o.name, o.tagline); }

    @Override
    protected String idOf(Organization o) { return o.id; }

    @Override
    protected void open(Organization o) {
        startActivity(o.isMine() ? Nav.org(requireContext(), o.id) : Nav.preview(requireContext(), o.id));
    }

    @Override
    protected int emptyText() { return R.string.empty_orgs; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) { return R.string.add; }

    @Override
    protected void add() {
        String[] choices = {getString(R.string.discover_orgs), getString(R.string.join_with_code), getString(R.string.create_org)};
        new MaterialAlertDialogBuilder(requireContext()).setItems(choices, (d, which) -> {
            if (which == 0) {
                startActivity(Nav.section(requireContext(), Section.DISCOVER, null));
            } else if (which == 1) {
                Dialogs.joinWithCode(activity());
            } else {
                startActivity(new Intent(requireContext(), OrgEditActivity.class));
            }
        }).show();
    }
}
