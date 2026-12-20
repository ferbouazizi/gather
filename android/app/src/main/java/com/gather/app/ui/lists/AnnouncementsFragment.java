package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.TableAnnouncements;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.AnnouncementEditActivity;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Rules;

import java.util.List;

public class AnnouncementsFragment extends ListScreen<Announcement> {
    @Override
    protected int title() { return R.string.announcements; }

    @Override
    protected int rowLayout() { return R.layout.row_announcement; }

    @Override
    protected List<Announcement> load(SQLiteDatabase db, String me, String org) { return TableAnnouncements.list(db, org); }

    @Override
    protected int[] filters() { return new int[]{R.string.all, R.string.important}; }

    @Override
    protected boolean passes(Announcement a, int f) { return f == 0 || a.important; }

    @Override
    protected void bind(View row, Announcement a, int position) { Rows.announcement(row, a, false); }

    @Override
    protected boolean matches(Announcement a, String s) { return Rules.contains(s, a.title, a.body, a.authorName); }

    @Override
    protected String idOf(Announcement a) { return a.id; }

    @Override
    protected void open(Announcement a) { startActivity(Nav.announcement(requireContext(), a.id)); }

    @Override
    protected int emptyText() { return R.string.empty_announcements; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) {
        return TableOrganizations.can(db, me, org, "announcements.publish") ? R.string.publish : 0;
    }

    @Override
    protected void add() { startActivity(Nav.edit(requireContext(), AnnouncementEditActivity.class, org(), null)); }
}
