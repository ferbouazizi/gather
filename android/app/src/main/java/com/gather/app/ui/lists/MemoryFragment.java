package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;

import androidx.annotation.NonNull;

import com.gather.app.R;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.TableMemory;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.Labels;
import com.gather.app.ui.MemoryEditActivity;
import com.gather.app.ui.Nav;
import com.gather.app.ui.Rows;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.List;

/** Organization Memory: the timeline of everything that mattered, whoever leads today. */
public class MemoryFragment extends ListScreen<MemoryEntry> {
    @Override
    protected int title() { return R.string.memory; }

    @Override
    protected int rowLayout() { return R.layout.row_memory; }

    @Override
    protected List<MemoryEntry> load(SQLiteDatabase db, String me, String org) { return TableMemory.list(db, org); }

    @Override
    public void onViewCreated(@NonNull View v, Bundle state) {
        super.onViewCreated(v, state);
        ((ListView) v.findViewById(R.id.list)).setDivider(null); // a line would cut the timeline
    }

    @Override
    protected int[] filters() {
        return new int[]{R.string.all, R.string.mem_achievement, R.string.event, R.string.mem_project,
                R.string.mem_decision, R.string.mem_leadership, R.string.mem_recruitment, R.string.mem_milestone, R.string.committee};
    }

    @Override
    protected boolean passes(MemoryEntry m, int f) {
        String[] codes = {"", "achievement", "event", "project", "decision", "leadership", "recruitment", "milestone", "committee"};
        return f == 0 || m.category.equals(codes[f]);
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_recent, R.string.sort_oldest}; }

    @Override
    protected Comparator<MemoryEntry> order(int s) {
        return s == 0 ? Comparator.comparingLong(m -> -m.occurredAt) : Comparator.comparingLong(m -> m.occurredAt);
    }

    @Override
    protected String subtitle(List<MemoryEntry> items) { return getString(R.string.memory_subtitle); }

    /** The year is written once, next to its first entry. */
    @Override
    protected void bind(View row, MemoryEntry m, int position) {
        Rows.memory(row, m, position == 0 || Dates.year(itemAt(position - 1).occurredAt) != Dates.year(m.occurredAt));
    }

    @Override
    protected boolean matches(MemoryEntry m, String s) {
        return Rules.contains(s, Labels.memoryTitle(requireContext(), m), m.description, m.authorName, String.valueOf(Dates.year(m.occurredAt)));
    }

    @Override
    protected String idOf(MemoryEntry m) { return m.id; }

    @Override
    protected void open(MemoryEntry m) { startActivity(Nav.memory(requireContext(), m.id)); }

    @Override
    protected int emptyText() { return R.string.empty_memory; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) {
        return TableOrganizations.can(db, me, org, "memory.write") ? R.string.add_memory : 0;
    }

    @Override
    protected void add() { startActivity(Nav.edit(requireContext(), MemoryEditActivity.class, org(), null)); }
}
