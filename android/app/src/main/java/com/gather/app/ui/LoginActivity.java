package com.gather.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Session;
import com.gather.app.sync.Account;
import com.gather.app.util.Rules;

public class LoginActivity extends AuthActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_login, 0);
        if (state == null) {
            ((EditText) findViewById(R.id.email)).setText(new Session(this).email());
        }
        click(R.id.submit, this::submit);
        ((EditText) findViewById(R.id.password)).setOnEditorActionListener((v, action, key) -> {
            submit();
            return true;
        });
        click(R.id.other, () -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });
        click(R.id.server, this::changeServer);
    }

    private void submit() {
        String email = Form.text(root(), R.id.email);
        String password = ((EditText) findViewById(R.id.password)).getText().toString();
        boolean ok = Form.check(root(), R.id.password, R.id.password_box, !password.isEmpty(), R.string.err_required);
        ok &= Form.check(root(), R.id.email, R.id.email_box, Rules.validEmail(email), R.string.err_email);
        if (ok) {
            send(() -> Account.login(this, email, password));
        }
    }

    private void changeServer() {
        Session s = new Session(this);
        Dialogs.input(this, R.string.server_address, R.string.server_help, s.server(), url -> {
            s.setServer(url.isEmpty() ? Session.DEFAULT_SERVER : Rules.normalizeUrl(url));
            message(s.server());
        });
    }
}
