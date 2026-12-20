package com.gather.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.sync.Account;
import com.gather.app.util.Rules;

public class RegisterActivity extends AuthActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_register, 0);
        click(R.id.submit, this::submit);
        click(R.id.other, () -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void submit() {
        String name = Form.text(root(), R.id.name), email = Form.text(root(), R.id.email);
        String university = Form.text(root(), R.id.university);
        String password = ((EditText) findViewById(R.id.password)).getText().toString();
        String confirm = ((EditText) findViewById(R.id.confirm)).getText().toString();
        // Checked from bottom to top, so that the cursor ends on the first field to correct.
        boolean ok = Form.check(root(), R.id.confirm, R.id.confirm_box, confirm.equals(password), R.string.err_confirm);
        ok &= Form.check(root(), R.id.password, R.id.password_box, Rules.strongPassword(password), R.string.password_rule);
        ok &= Form.check(root(), R.id.email, R.id.email_box, Rules.validEmail(email), R.string.err_email);
        ok &= Form.required(root(), R.id.name, R.id.name_box);
        if (ok) {
            send(() -> Account.register(this, name, email, university, password));
        }
    }
}
