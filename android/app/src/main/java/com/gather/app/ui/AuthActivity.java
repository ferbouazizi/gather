package com.gather.app.ui;

import android.content.Intent;
import android.view.View;

import com.gather.app.R;
import com.gather.app.sync.ApiException;
import com.gather.app.util.Async;

import org.json.JSONException;

import java.io.IOException;

/** Shared by Login and Register: one network call with a progress bar and a readable error. */
abstract class AuthActivity extends BaseActivity {
    interface Call {
        void run() throws IOException, ApiException, JSONException;
    }

    @Override
    protected boolean needsSession() { return false; }

    protected View root() { return findViewById(android.R.id.content); }

    protected void send(Call call) {
        busy(true);
        text(R.id.error, "");
        Async.load(() -> {
            try {
                call.run();
                return "";
            } catch (ApiException e) {
                return Labels.error(this, e.code);
            } catch (IOException | JSONException e) {
                return getString(R.string.err_network);
            }
        }, error -> {
            busy(false);
            if (error.isEmpty()) {
                // New task: "back" must not return to the login form.
                startActivity(new Intent(this, HomeActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            } else {
                text(R.id.error, error);
            }
        });
    }

    private void busy(boolean busy) {
        findViewById(R.id.progress).setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        findViewById(R.id.submit).setEnabled(!busy);
    }
}
