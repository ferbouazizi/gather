package com.gather.app.ui;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import androidx.fragment.app.Fragment;

import com.gather.app.data.Actions;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.sync.SyncManager;

/** Part of a screen that redraws itself when the data changes. */
public abstract class BaseFragment extends Fragment {
    private final Runnable onChange = this::refresh;

    protected BaseFragment(int layout) { super(layout); }

    protected abstract void refresh();

    protected BaseActivity screen() { return (BaseActivity) requireActivity(); }

    protected String me() { return new Session(requireContext()).userId(); }

    protected SQLiteDatabase db() { return GatherDb.get(requireContext()).getReadableDatabase(); }

    protected Actions actions() { return new Actions(requireContext()); }

    protected <V extends View> V find(int id) { return requireView().findViewById(id); }

    @Override
    public void onStart() {
        super.onStart();
        SyncManager.get(requireContext()).addListener(onChange);
        refresh();
    }

    @Override
    public void onStop() {
        SyncManager.get(requireContext()).removeListener(onChange);
        super.onStop();
    }
}
