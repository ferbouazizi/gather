package com.gather.app.ui.lists;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.gather.app.R;
import com.gather.app.data.SyncQueue;
import com.gather.app.ui.BaseActivity;
import com.gather.app.ui.BaseFragment;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Async;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Every list of the app: title, search, filters, sort, ListView with a custom adapter, empty state, "add" button.
 * A subclass only says what to load, how to draw a row, and which filters and sorts exist.
 */
public abstract class ListScreen<T> extends BaseFragment {
    private final List<T> all = new ArrayList<>();
    private Set<String> pending = new HashSet<>();
    private RowAdapter adapter;
    private int filter, sort;
    private String search = "";

    protected ListScreen() { super(R.layout.fragment_list); }

    // ---- What a subclass describes ------------------------------------------------------

    protected abstract int title();

    protected abstract int rowLayout();

    /** In the background. */
    protected abstract List<T> load(SQLiteDatabase db, String me, String org);

    protected abstract void bind(View row, T item, int position);

    protected abstract boolean matches(T item, String search);

    protected abstract void open(T item);

    /** Text ids of the chips; the first is selected at the start. */
    protected int[] filters() { return new int[0]; }

    protected boolean passes(T item, int filter) { return true; }

    protected int[] sorts() { return new int[0]; }

    protected Comparator<T> order(int sort) { return null; }

    protected int emptyTitle() { return R.string.empty_title; }

    protected abstract int emptyText();

    /** 0 = no button. Called in the background, because it may check a permission. */
    protected int addLabel(SQLiteDatabase db, String me, String org) { return 0; }

    protected int addIcon() { return R.drawable.ic_add; }

    protected void add() { }

    /** Id used to show the "waiting to be sent" mark. */
    protected String idOf(T item) { return null; }

    protected String subtitle(List<T> items) { return ""; }

    // ---- The common work -------------------------------------------------------------------

    protected String org() { return getArguments() == null ? null : getArguments().getString(Nav.ORG); }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle state) {
        if (state != null) {
            filter = state.getInt("filter");
            sort = state.getInt("sort");
        }
        Rows.text(v, R.id.title, getString(title()));
        adapter = new RowAdapter(requireContext());
        ListView list = v.findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> open(adapter.getItem(position)));

        ((EditText) v.findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                search = s.toString();
                showRows();
            }
        });

        ChipGroup chips = v.findViewById(R.id.filters);
        for (int i = 0; i < filters().length; i++) {
            int position = i;
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(filters()[i]);
            chip.setCheckable(true);
            chip.setChecked(i == filter);
            chip.setOnClickListener(x -> {
                filter = position;
                showRows();
            });
            chips.addView(chip);
        }
        v.findViewById(R.id.filters_scroll).setVisibility(filters().length == 0 ? View.GONE : View.VISIBLE);

        View sortButton = v.findViewById(R.id.sort);
        if (sorts().length == 0) { // the search field takes its place
            sortButton.setVisibility(View.GONE);
            ((ViewGroup.MarginLayoutParams) v.findViewById(R.id.search).getLayoutParams())
                    .setMarginEnd(Math.round(12 * getResources().getDisplayMetrics().density));
        }
        sortButton.setOnClickListener(x -> {
            PopupMenu menu = new PopupMenu(requireContext(), x);
            for (int i = 0; i < sorts().length; i++) {
                menu.getMenu().add(1, i, i, sorts()[i]).setCheckable(true).setChecked(i == sort);
            }
            menu.getMenu().setGroupCheckable(1, true, true);
            menu.setOnMenuItemClickListener(item -> {
                sort = item.getItemId();
                showRows();
                return true;
            });
            menu.show();
        });
        v.findViewById(R.id.add).setOnClickListener(x -> add());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("filter", filter);
        out.putInt("sort", sort);
    }

    @Override
    protected void refresh() {
        String me = me(), org = org();
        if (me == null) {
            return;
        }
        SQLiteDatabase db = db();
        Async.run(() -> {
            List<T> loaded = load(db, me, org);
            Set<String> waiting = SyncQueue.touchedIds(db);
            int add = addLabel(db, me, org);
            Async.onScreen(() -> {
                if (getView() == null || !isAdded()) {
                    return; // the user already left
                }
                all.clear();
                all.addAll(loaded);
                pending = waiting;
                find(R.id.loading).setVisibility(View.GONE);
                ExtendedFloatingActionButton button = find(R.id.add);
                button.setVisibility(add == 0 ? View.GONE : View.VISIBLE);
                if (add != 0) {
                    button.setText(add);
                    button.setIconResource(addIcon());
                }
                Rows.text(requireView(), R.id.subtitle, subtitle(all));
                showRows();
            });
        }, () -> { });
    }

    /** Filter + search + sort, in memory: immediate, and works offline. */
    private void showRows() {
        List<T> shown = new ArrayList<>();
        for (T item : all) {
            if ((filters().length == 0 || passes(item, filter)) && (search.trim().isEmpty() || matches(item, search))) {
                shown.add(item);
            }
        }
        Comparator<T> order = order(sort);
        if (order != null) {
            shown.sort(order);
        }
        adapter.clear();
        adapter.addAll(shown);
        find(R.id.empty).setVisibility(shown.isEmpty() && find(R.id.loading).getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
        boolean searching = !search.trim().isEmpty();
        Rows.text(requireView(), R.id.empty_title, getString(searching ? R.string.no_result : emptyTitle()));
        Rows.text(requireView(), R.id.empty_text, getString(searching ? R.string.no_result_text : emptyText()));
    }

    protected T itemAt(int position) { return adapter.getItem(position); }

    protected BaseActivity activity() { return screen(); }

    /** Custom adapter, as in the course: reuses the rows that leave the screen (convertView). */
    private class RowAdapter extends ArrayAdapter<T> {
        RowAdapter(Context c) { super(c, 0); }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View row = convertView != null ? convertView : getLayoutInflater().inflate(rowLayout(), parent, false);
            T item = getItem(position);
            bind(row, item, position);
            View mark = row.findViewById(R.id.pending);
            if (mark != null) {
                mark.setVisibility(pending.contains(idOf(item)) ? View.VISIBLE : View.GONE);
            }
            return row;
        }
    }
}
