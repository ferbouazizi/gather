package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.TableEvents;
import com.gather.app.ui.BaseFragment;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.ui.Section;
import com.gather.app.util.Async;
import com.gather.app.util.Dates;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Events tab: what I organize, then what I attend. Two different relationships, read from two tables
 * (event_organizers and event_registrations). Each part has its own All / Upcoming / Past filter.
 */
public class MyEventsFragment extends BaseFragment {
    private static final int[] CHIPS = {R.id.all, R.id.upcoming, R.id.past};

    /** One of the two parts. Its filter belongs to it: changing one never changes the other. */
    private static class Part {
        final int title, advice;
        final int[] nothing; // one message per filter
        List<Event> events = new ArrayList<>();
        int filter;

        Part(int title, int advice, int... nothing) {
            this.title = title;
            this.advice = advice;
            this.nothing = nothing;
        }

        List<Event> shown(long now) {
            List<Event> list = new ArrayList<>();
            for (Event e : events) {
                if (filter == 0 || (filter == 1 ? e.isUpcoming(now) : e.isPast(now))) {
                    list.add(e);
                }
            }
            list.sort(Event.agenda(now));
            return list;
        }
    }

    private final Part organized = new Part(R.string.events_organize, R.string.no_organized_advice,
            R.string.no_organized, R.string.no_organized_upcoming, R.string.no_organized_past);
    private final Part attended = new Part(R.string.events_attend, R.string.no_attended_advice,
            R.string.no_attended, R.string.no_attended_upcoming, R.string.no_attended_past);
    private final PartsAdapter adapter = new PartsAdapter();
    private Set<String> pending = new HashSet<>();

    public MyEventsFragment() { super(R.layout.fragment_my_events); }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        if (state != null) {
            organized.filter = state.getInt("organized");
            attended.filter = state.getInt("attended");
        }
        ListView list = v.findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> {
            if (adapter.getItem(position) instanceof Event) {
                startActivity(Nav.event(requireContext(), ((Event) adapter.getItem(position)).id));
            }
        });
        v.findViewById(R.id.explore).setOnClickListener(x -> startActivity(Nav.section(requireContext(), Section.EVENTS, null)));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("organized", organized.filter);
        out.putInt("attended", attended.filter);
    }

    @Override
    protected void refresh() {
        String me = me();
        if (me == null) {
            return;
        }
        SQLiteDatabase db = db();
        Async.run(() -> {
            List<Event> mine = TableEvents.organizedByMe(db, me), going = TableEvents.attendedByMe(db, me);
            Set<String> waiting = SyncQueue.touchedIds(db);
            Async.onScreen(() -> {
                organized.events = mine;
                attended.events = going;
                pending = waiting;
                adapter.show();
            });
        }, () -> { });
    }

    /** Three kinds of rows in one ListView: the head of a part, an event, "nothing here". */
    private class PartsAdapter extends BaseAdapter {
        private final List<Object> rows = new ArrayList<>(); // Part, Event, or Integer (text of an empty part)

        void show() {
            rows.clear();
            for (Part p : new Part[]{organized, attended}) {
                List<Event> shown = p.shown(Dates.now());
                rows.add(p);
                rows.addAll(shown);
                if (shown.isEmpty()) {
                    rows.add(p.nothing[p.filter]);
                }
            }
            notifyDataSetChanged();
        }

        @Override
        public int getCount() { return rows.size(); }

        @Override
        public Object getItem(int position) { return rows.get(position); }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public int getViewTypeCount() { return 3; }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position) instanceof Part ? 0 : rows.get(position) instanceof Event ? 1 : 2;
        }

        @Override
        public boolean isEnabled(int position) { return rows.get(position) instanceof Event; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            int type = getItemViewType(position);
            int layout = type == 0 ? R.layout.row_events_header : type == 1 ? R.layout.row_event : R.layout.row_empty;
            View row = convertView != null ? convertView : getLayoutInflater().inflate(layout, parent, false);
            Object item = rows.get(position);
            if (item instanceof Part) {
                head(row, (Part) item);
            } else if (item instanceof Event) {
                Rows.event(row, (Event) item, true);
                row.findViewById(R.id.pending).setVisibility(pending.contains(((Event) item).id) ? View.VISIBLE : View.GONE);
            } else {
                int text = (Integer) item;
                ((TextView) row.findViewById(R.id.title)).setText(text);
                boolean first = text == organized.nothing[organized.filter];
                ((TextView) row.findViewById(R.id.detail)).setText(first ? organized.advice : attended.advice);
            }
            return row;
        }

        private void head(View row, Part p) {
            ((TextView) row.findViewById(R.id.heading)).setText(p.title);
            ((TextView) row.findViewById(R.id.number)).setText(String.valueOf(p.shown(Dates.now()).size()));
            ((ChipGroup) row.findViewById(R.id.filters)).check(CHIPS[p.filter]);
            for (int i = 0; i < CHIPS.length; i++) {
                int filter = i;
                row.findViewById(CHIPS[i]).setOnClickListener(x -> {
                    p.filter = filter;
                    show();
                });
            }
        }
    }
}
