package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.EventEditActivity;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.List;

/** Events of one organization. Without "org" argument: all the events I may see, also those open to every student. */
public class EventsFragment extends ListScreen<Event> {
    @Override
    protected int title() { return org() == null ? R.string.all_events : R.string.events; }

    @Override
    protected int rowLayout() { return R.layout.row_event; }

    @Override
    protected List<Event> load(SQLiteDatabase db, String me, String org) { return TableEvents.list(db, me, org); }

    @Override
    protected int[] filters() { return new int[]{R.string.all, R.string.upcoming, R.string.past, R.string.i_attend}; }

    @Override
    protected boolean passes(Event e, int f) {
        long now = Dates.now();
        return f == 0 || (f == 1 ? e.isUpcoming(now) : f == 2 ? e.isPast(now) : e.iAmRegistered);
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_soonest, R.string.sort_latest, R.string.sort_name}; }

    @Override
    protected Comparator<Event> order(int s) {
        return s == 0 ? Event.agenda(Dates.now())
                : s == 1 ? Comparator.comparingLong(e -> -e.startsAt) : Comparator.comparing(e -> e.title.toLowerCase());
    }

    @Override
    protected void bind(View row, Event e, int position) { Rows.event(row, e, org() == null); }

    @Override
    protected boolean matches(Event e, String s) { return Rules.contains(s, e.title, e.location, e.orgName, e.description); }

    @Override
    protected String idOf(Event e) { return e.id; }

    @Override
    protected void open(Event e) { startActivity(Nav.event(requireContext(), e.id)); }

    @Override
    protected int emptyText() { return R.string.empty_events; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) {
        return org != null && TableOrganizations.can(db, me, org, "events.manage") ? R.string.new_event : 0;
    }

    @Override
    protected void add() { startActivity(Nav.edit(requireContext(), EventEditActivity.class, org(), null)); }
}
