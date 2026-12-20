package com.gather.app.ui;

import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.gather.app.R;
import com.gather.app.data.Actions;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.sync.SyncManager;
import com.gather.app.util.Async;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * Common behaviour of the screens: tool bar with "back", messages, confirmation,
 * and refresh() each time the data changes (local action or synchronization).
 */
public abstract class BaseActivity extends AppCompatActivity {
    protected String me;
    protected Actions actions;
    private final Runnable onChange = this::refresh;

    /** False only for the screens shown before login. */
    protected boolean needsSession() { return true; }

    /** Returns false when nobody is connected: the caller must stop there. */
    protected boolean screen(int layout, int title) {
        me = new Session(this).userId();
        if (needsSession() && me == null) {
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
            return false;
        }
        actions = new Actions(this);
        setContentView(layout);
        MaterialToolbar bar = findViewById(R.id.bar);
        if (bar != null) {
            bar.setTitle(title == 0 ? "" : getString(title));
            bar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
        return true;
    }

    /** Recent Android versions draw under the status bar and the keyboard: keep the content out of there. */
    @Override
    public void setContentView(int layout) {
        super.setContentView(layout);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, all) -> {
            Insets i = all.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected MaterialToolbar bar() { return findViewById(R.id.bar); }

    protected SQLiteDatabase db() { return GatherDb.get(this).getReadableDatabase(); }

    protected String extra(String name) { return getIntent().getStringExtra(name); }

    @Override
    protected void onStart() {
        super.onStart();
        SyncManager.get(this).addListener(onChange);
        if (me != null || !needsSession()) {
            refresh();
        }
    }

    @Override
    protected void onStop() {
        SyncManager.get(this).removeListener(onChange);
        super.onStop();
    }

    /** Reads SQLite again and redraws. */
    protected void refresh() { }

    protected void text(int id, CharSequence s) {
        TextView v = findViewById(id);
        v.setText(s);
        v.setVisibility(s == null || s.length() == 0 ? View.GONE : View.VISIBLE);
    }

    protected void show(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    protected void click(int id, Runnable r) { findViewById(id).setOnClickListener(v -> r.run()); }

    public void message(CharSequence text) {
        Snackbar.make(findViewById(android.R.id.content), text, Snackbar.LENGTH_LONG).show();
    }

    /** An action on the database, in the background. */
    public void act(Runnable action) { Async.run(action, () -> { }); }

    /** Saves in the background, then closes this screen. */
    protected void saveAndClose(Runnable action) { Async.run(action, this::finish); }

    public void confirm(int title, int text, int button, Runnable action) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setMessage(text)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(button, (d, w) -> action.run()).show();
    }

    /** Shares plain text with any app the user chooses (implicit Intent). */
    protected void share(String text) {
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text), getString(R.string.share)));
    }

    /** Opens something in another app, and says so if no app can. */
    protected void openOutside(Intent i) {
        try {
            startActivity(i);
        } catch (android.content.ActivityNotFoundException e) {
            message(getString(R.string.no_app));
        }
    }
}
