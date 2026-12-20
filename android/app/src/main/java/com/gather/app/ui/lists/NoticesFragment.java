package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Notice;
import com.gather.app.data.TableNotices;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;

import java.util.List;

public class NoticesFragment extends ListScreen<Notice> {
    @Override
    protected int title() { return R.string.notifications; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Notice> load(SQLiteDatabase db, String me, String org) { return TableNotices.list(db); }

    @Override
    protected int[] filters() { return new int[]{R.string.all, R.string.unread_filter}; }

    @Override
    protected boolean passes(Notice n, int f) { return f == 0 || !n.read; }

    @Override
    protected void bind(View row, Notice n, int position) {
        int icon = n.type.startsWith("task") ? R.drawable.ic_tasks : n.type.startsWith("event") ? R.drawable.ic_events
                : n.type.equals("announcement") ? R.drawable.ic_megaphone : R.drawable.ic_orgs;
        Rows.item(row, icon, Labels.notice(requireContext(), n), (n.orgName == null ? "" : n.orgName + " · ") + Dates.ago(requireContext(), n.createdAt),
                n.read ? null : getString(R.string.new_tag));
    }

    @Override
    protected boolean matches(Notice n, String s) { return Rules.contains(s, Labels.notice(requireContext(), n), n.orgName); }

    @Override
    protected String idOf(Notice n) { return n.id; }

    @Override
    protected void open(Notice n) {
        if (!n.read) {
            activity().act(() -> actions().readNotice(n.id));
        }
        startActivity(Nav.forNotice(requireContext(), n));
    }

    @Override
    protected int emptyText() { return R.string.empty_notices; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) { return TableNotices.unread(db) > 0 ? R.string.read_all : 0; }

    @Override
    protected int addIcon() { return R.drawable.ic_check; }

    @Override
    protected void add() { activity().act(() -> actions().readNotice(null)); }
}
