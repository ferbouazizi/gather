package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.data.SyncQueue;
import com.gather.app.sync.SyncManager;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Rows;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** The sync queue made visible: what waits, what was refused and why, with "retry" and "discard". */
public class SyncFragment extends ListScreen<SyncQueue.Op> {
    @Override
    protected int title() { return R.string.sync_title; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<SyncQueue.Op> load(SQLiteDatabase db, String me, String org) { return SyncQueue.all(db); }

    @Override
    protected String subtitle(List<SyncQueue.Op> items) {
        SyncManager.State s = SyncManager.get(requireContext()).state();
        long last = new Session(requireContext()).lastSync();
        String state = s == SyncManager.State.RUNNING ? getString(R.string.sync_running)
                : s == SyncManager.State.OFFLINE ? getString(R.string.offline)
                : s == SyncManager.State.SESSION_EXPIRED ? getString(R.string.session_expired)
                : items.isEmpty() ? getString(R.string.sync_ok) : ""; // never "up to date" while something waits
        String when = last == 0 ? "" : getString(R.string.last_sync, Dates.ago(requireContext(), last));
        return state + (state.isEmpty() || when.isEmpty() ? "" : "\n") + when;
    }

    @Override
    protected void bind(View row, SyncQueue.Op op, int position) {
        boolean waiting = op.status.equals("pending");
        Rows.item(row, waiting ? R.drawable.ic_sync : R.drawable.ic_offline,
                Labels.operation(requireContext(), op.type) + (op.subject.isEmpty() ? "" : " · " + op.subject),
                waiting ? Dates.ago(requireContext(), op.createdAt) : Labels.error(requireContext(), op.code),
                getString(waiting ? R.string.waiting : op.status.equals("conflict") ? R.string.conflict : R.string.refused));
    }

    @Override
    protected boolean matches(SyncQueue.Op op, String s) {
        return Rules.contains(s, op.subject, Labels.operation(requireContext(), op.type));
    }

    @Override
    protected void open(SyncQueue.Op op) {
        if (op.status.equals("pending")) {
            SyncManager.get(requireContext()).request();
            return;
        }
        SQLiteDatabase db = GatherDb.get(requireContext()).getWritableDatabase();
        SyncManager sync = SyncManager.get(requireContext());
        new MaterialAlertDialogBuilder(requireContext()).setTitle(op.subject.isEmpty() ? Labels.operation(requireContext(), op.type) : op.subject)
                .setMessage(Labels.error(requireContext(), op.code))
                .setPositiveButton(op.status.equals("conflict") ? R.string.keep_mine : R.string.retry, (d, w) -> activity().act(() -> {
                    SyncQueue.retry(db, op);
                    sync.localChange();
                }))
                .setNegativeButton(R.string.discard, (d, w) -> activity().act(() -> {
                    SyncQueue.remove(db, op.opId);
                    sync.localChange();
                }))
                .setNeutralButton(R.string.cancel, null).show();
    }

    @Override
    protected int emptyTitle() { return R.string.all_sent; }

    @Override
    protected int emptyText() { return R.string.empty_sync; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) { return R.string.sync_now; }

    @Override
    protected int addIcon() { return R.drawable.ic_sync; }

    @Override
    protected void add() { SyncManager.get(requireContext()).request(); }
}
