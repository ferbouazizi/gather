package com.gather.app.ui;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.gather.app.R;
import com.gather.app.data.Member;
import com.gather.app.data.Session;
import com.gather.app.sync.ApiClient;
import com.gather.app.sync.ApiException;
import com.gather.app.sync.SyncManager;
import com.gather.app.util.Async;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Dialogs {
    private Dialogs() { }

    /** A dialog around a small form. It closes only when save returns true. */
    public static void form(Activity a, int title, View form, int button, BooleanSupplier save) {
        AlertDialog d = new MaterialAlertDialogBuilder(a).setTitle(title).setView(form)
                .setNegativeButton(R.string.cancel, null).setPositiveButton(button, null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (save.getAsBoolean()) {
                d.dismiss();
            }
        });
    }

    public static void input(Activity a, int title, int hint, String initial, Consumer<String> done) {
        View form = a.getLayoutInflater().inflate(R.layout.dialog_input, null);
        ((TextInputLayout) form.findViewById(R.id.input_box)).setHint(hint);
        ((EditText) form.findViewById(R.id.input)).setText(initial);
        form(a, title, form, R.string.ok, () -> {
            done.accept(Form.text(form, R.id.input));
            return true;
        });
    }

    /** Card of a person. The caller adds the buttons its role allows. */
    public static MaterialAlertDialogBuilder person(Activity a, Member m, String role) {
        View card = a.getLayoutInflater().inflate(R.layout.dialog_person, null);
        ((TextView) card.findViewById(R.id.monogram)).setTextSize(28);
        Rows.avatar(card, m);
        Rows.text(card, R.id.name, m.name);
        Rows.text(card, R.id.tag, role);
        Rows.text(card, R.id.detail, Stream.of(m.email, m.university).filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.joining("\n")));
        Rows.text(card, R.id.bio, m.bio);
        return new MaterialAlertDialogBuilder(a).setView(card);
    }

    /** Joining with a code needs the server: only it knows which codes are valid. */
    public static void joinWithCode(BaseActivity a) {
        input(a, R.string.join_with_code, R.string.invite_code, "", code -> {
            if (code.isEmpty()) {
                return;
            }
            Async.load(() -> {
                try {
                    String org = new ApiClient(a).post("join.php", new JSONObject().put("code", code)).getString("org_id");
                    SyncManager.get(a).runNow();
                    return new String[]{org, null};
                } catch (ApiException e) {
                    return new String[]{null, Labels.error(a, e.code)};
                } catch (IOException | JSONException e) {
                    return new String[]{null, a.getString(R.string.err_needs_network)};
                }
            }, r -> {
                if (r[0] != null && new Session(a).isOpen()) {
                    a.startActivity(Nav.org(a, r[0]));
                } else {
                    a.message(r[1]);
                }
            });
        });
    }
}
