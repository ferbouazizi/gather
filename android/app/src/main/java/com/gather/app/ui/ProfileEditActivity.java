package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Member;
import com.gather.app.data.TableMembers;
import com.gather.app.sync.ApiClient;
import com.gather.app.sync.ApiException;
import com.gather.app.util.Async;
import com.gather.app.util.Rules;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

public class ProfileEditActivity extends BaseActivity {
    private Member person;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_profile_edit, R.string.edit_profile)) {
            return;
        }
        person = TableMembers.person(db(), me);
        if (person == null) { // first synchronization not finished yet
            finish();
            return;
        }
        ((EditText) findViewById(R.id.name)).setText(person.name);
        ((EditText) findViewById(R.id.university)).setText(person.university);
        ((EditText) findViewById(R.id.bio)).setText(person.bio);
        click(R.id.save, this::save);
        click(R.id.change, this::changePassword);
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        if (!Form.required(root, R.id.name, R.id.name_box)) {
            return;
        }
        person.name = Form.text(root, R.id.name);
        person.university = Form.text(root, R.id.university);
        person.bio = Form.text(root, R.id.bio);
        saveAndClose(() -> actions.saveProfile(person));
    }

    /** Online only: a password must never wait in the phone's queue. */
    private void changePassword() {
        View root = findViewById(android.R.id.content);
        String current = ((EditText) findViewById(R.id.current)).getText().toString();
        String next = ((EditText) findViewById(R.id.password)).getText().toString();
        boolean ok = Form.check(root, R.id.password, R.id.password_box, Rules.strongPassword(next), R.string.password_rule);
        ok &= Form.check(root, R.id.current, R.id.current_box, !current.isEmpty(), R.string.err_required);
        if (!ok) {
            return;
        }
        findViewById(R.id.change).setEnabled(false);
        Async.load(() -> {
            try {
                new ApiClient(this).post("password.php", new JSONObject().put("current", current).put("new", next));
                return getString(R.string.password_changed);
            } catch (ApiException e) {
                return Labels.error(this, e.code);
            } catch (IOException | JSONException e) {
                return getString(R.string.err_needs_network);
            }
        }, result -> {
            findViewById(R.id.change).setEnabled(true);
            if (result.equals(getString(R.string.password_changed))) {
                ((EditText) findViewById(R.id.current)).setText("");
                ((EditText) findViewById(R.id.password)).setText("");
            }
            message(result);
        });
    }
}
