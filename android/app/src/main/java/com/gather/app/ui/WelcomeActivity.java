package com.gather.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.core.view.WindowCompat;

import com.gather.app.R;
import com.gather.app.data.Session;

/** First screen. Skipped when a session is already open (session persistence). */
public class WelcomeActivity extends BaseActivity {
    @Override
    protected boolean needsSession() { return false; }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (new Session(this).isOpen()) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }
        screen(R.layout.activity_welcome, 0);
        // The blue continues behind the clock of the phone, which becomes white.
        findViewById(android.R.id.content).setBackgroundResource(R.drawable.welcome);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        click(R.id.create, () -> startActivity(new Intent(this, RegisterActivity.class)));
        click(R.id.login, () -> startActivity(new Intent(this, LoginActivity.class)));
    }
}
