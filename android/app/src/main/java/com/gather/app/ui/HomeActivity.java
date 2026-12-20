package com.gather.app.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.result.ActivityResultLauncher;
import androidx.fragment.app.Fragment;

import com.gather.app.R;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.TableNotices;
import com.gather.app.sync.SyncManager;
import com.gather.app.ui.lists.MyEventsFragment;
import com.gather.app.ui.lists.OrgsFragment;
import com.gather.app.ui.lists.TasksFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.Timer;
import java.util.TimerTask;

/** "My GATHER": the personal space, with five tabs. */
public class HomeActivity extends BaseActivity {
    private static final long REFRESH_EVERY = 60_000;
    private final ActivityResultLauncher<String> askPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });
    private Timer timer;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_home, 0)) {
            return;
        }
        BottomNavigationView tabs = findViewById(R.id.tabs);
        tabs.setOnItemSelectedListener(item -> {
            open(item.getItemId());
            return true;
        });
        if (state == null) {
            open(R.id.tab_home);
            if (Build.VERSION.SDK_INT >= 33) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        click(R.id.bell, () -> startActivity(Nav.section(this, Section.NOTICES, null)));
        click(R.id.menu, this::menu);
        findViewById(R.id.strip).setOnClickListener(v -> {
            if (SyncManager.get(this).state() == SyncManager.State.SESSION_EXPIRED) {
                startActivity(new Intent(this, LoginActivity.class));
            } else {
                startActivity(Nav.section(this, Section.SYNC, null));
            }
        });
    }

    /** Everything that is not one of the five tabs. */
    private void menu() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        sheet.setContentView(R.layout.sheet_menu);
        LinearLayout links = sheet.findViewById(R.id.links);
        link(sheet, links, R.drawable.ic_compass, R.string.discover_orgs, () -> startActivity(Nav.section(this, Section.DISCOVER, null)));
        link(sheet, links, R.drawable.ic_link, R.string.join_with_code, () -> Dialogs.joinWithCode(this));
        link(sheet, links, R.drawable.ic_add, R.string.create_org, () -> startActivity(new Intent(this, OrgEditActivity.class)));
        link(sheet, links, R.drawable.ic_events, R.string.all_events, () -> startActivity(Nav.section(this, Section.EVENTS, null)));
        link(sheet, links, R.drawable.ic_settings, R.string.preferences, () -> startActivity(new Intent(this, PreferencesActivity.class)));
        link(sheet, links, R.drawable.ic_sync, R.string.sync_title, () -> startActivity(Nav.section(this, Section.SYNC, null)));
        sheet.show();
    }

    private void link(BottomSheetDialog sheet, LinearLayout box, int icon, int label, Runnable action) {
        Rows.section(box, icon, label, "", () -> {
            sheet.dismiss();
            action.run();
        });
    }

    private void open(int tab) {
        Fragment f = tab == R.id.tab_orgs ? new OrgsFragment() : tab == R.id.tab_tasks ? new TasksFragment()
                : tab == R.id.tab_events ? new MyEventsFragment() : tab == R.id.tab_profile ? new ProfileFragment()
                : new HomeFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.content, f).commit();
    }

    public void select(int tab) { ((BottomNavigationView) findViewById(R.id.tabs)).setSelectedItemId(tab); }

    /** While the app is visible, a Timer synchronizes every minute: changes of other people appear by themselves. */
    @Override
    protected void onStart() {
        super.onStart();
        if (me == null) {
            return;
        }
        timer = new Timer("sync", true);
        timer.schedule(new TimerTask() {
            @Override
            public void run() { SyncManager.get(HomeActivity.this).request(); }
        }, 0, REFRESH_EVERY);
    }

    @Override
    protected void onStop() {
        if (timer != null) {
            timer.cancel();
        }
        super.onStop();
    }

    /** The badge of the bell, and a strip that says honestly what is not synchronized. Hidden when all is well. */
    @Override
    protected void refresh() {
        int unread = TableNotices.unread(db());
        text(R.id.bell_count, unread == 0 ? "" : unread > 99 ? "99+" : String.valueOf(unread));
        findViewById(R.id.bell).setContentDescription(getResources().getQuantityString(R.plurals.unread, unread, unread));
        SyncManager.State s = SyncManager.get(this).state();
        int waiting = SyncQueue.count(db(), "pending");
        int refused = SyncQueue.count(db(), "conflict") + SyncQueue.count(db(), "rejected");
        String text = "";
        int icon = R.drawable.ic_sync;
        if (s == SyncManager.State.SESSION_EXPIRED) {
            text = getString(R.string.session_expired);
        } else if (refused > 0) {
            text = getResources().getQuantityString(R.plurals.sync_refused, refused, refused);
        } else if (s == SyncManager.State.OFFLINE) {
            icon = R.drawable.ic_offline;
            text = waiting == 0 ? getString(R.string.offline)
                    : getResources().getQuantityString(R.plurals.offline_waiting, waiting, waiting);
        }
        TextView strip = findViewById(R.id.strip);
        strip.setText(text);
        strip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        strip.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
