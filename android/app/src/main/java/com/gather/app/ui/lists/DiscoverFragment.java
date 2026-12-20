package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Organization;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.List;

/** Public and hybrid organizations I do not belong to yet. Private ones are never sent to this phone. */
public class DiscoverFragment extends ListScreen<Organization> {
    @Override
    protected int title() { return R.string.discover; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Organization> load(SQLiteDatabase db, String me, String org) { return TableOrganizations.discoverable(db, me); }

    @Override
    protected int[] filters() { return new int[]{R.string.all, R.string.open_to_all, R.string.by_invitation}; }

    @Override
    protected boolean passes(Organization o, int f) { return f == 0 || o.visibility.equals(f == 1 ? "public" : "hybrid"); }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_name, R.string.sort_members, R.string.sort_recent}; }

    @Override
    protected Comparator<Organization> order(int s) {
        return s == 0 ? Comparator.comparing(o -> o.name.toLowerCase())
                : s == 1 ? Comparator.comparingInt(o -> -o.memberCount) : Comparator.comparingLong(o -> -o.createdAt);
    }

    @Override
    protected void bind(View row, Organization o, int position) { Rows.organization(row, o); }

    @Override
    protected boolean matches(Organization o, String s) {
        return Rules.contains(s, o.name, o.tagline, o.description, Labels.orgCategory(requireContext(), o.category));
    }

    @Override
    protected String idOf(Organization o) { return o.id; }

    @Override
    protected void open(Organization o) { startActivity(Nav.preview(requireContext(), o.id)); }

    @Override
    protected int emptyText() { return R.string.empty_discover; }
}
