package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import com.gather.app.R;
import com.gather.app.data.Organization;
import com.gather.app.data.TableOrganizations;

/** What a visitor sees of an organization, and how to enter: request, answer an invitation, or use a code. */
public class OrgPreviewActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_org_preview, 0);
    }

    @Override
    protected void refresh() {
        Organization o = TableOrganizations.find(db(), me, extra(Nav.ID));
        if (o == null) {
            finish();
            return;
        }
        if (o.isMine()) { // accepted: go inside
            startActivity(Nav.org(this, o.id));
            finish();
            return;
        }
        text(R.id.name, o.name);
        Rows.mark(findViewById(R.id.mark), o.name);
        text(R.id.tagline, o.university.isEmpty() ? o.tagline : (o.tagline.isEmpty() ? "" : o.tagline + "\n") + o.university);
        text(R.id.detail, Labels.orgCategory(this, o.category) + " · " + Labels.visibility(this, o.visibility) + " · "
                + getResources().getQuantityString(R.plurals.members_count, o.memberCount, o.memberCount));
        text(R.id.about, o.description);
        if ("invited".equals(o.myStatus)) {
            buttons(R.string.state_invited, R.string.accept_invitation, () -> actions.answerInvitation(o, true),
                    R.string.decline, () -> actions.answerInvitation(o, false));
        } else if ("pending".equals(o.myStatus)) {
            buttons(R.string.state_pending, 0, null, R.string.cancel_request, () -> actions.leave(o));
        } else if ("public".equals(o.visibility)) {
            buttons(R.string.state_public, R.string.ask_to_join, () -> actions.requestMembership(o), 0, null);
        } else {
            buttons(R.string.state_hybrid, 0, null, 0, null);
            Button code = findViewById(R.id.second);
            code.setVisibility(View.VISIBLE);
            code.setText(R.string.join_with_code);
            code.setOnClickListener(v -> Dialogs.joinWithCode(this));
        }
    }

    private void buttons(int state, int main, Runnable onMain, int second, Runnable onSecond) {
        text(R.id.state, getString(state));
        button(R.id.main, main, onMain);
        button(R.id.second, second, onSecond);
    }

    private void button(int id, int label, Runnable action) {
        Button b = findViewById(id);
        b.setVisibility(label == 0 ? View.GONE : View.VISIBLE);
        if (label != 0) {
            b.setText(label);
            b.setOnClickListener(v -> act(action));
        }
    }
}
