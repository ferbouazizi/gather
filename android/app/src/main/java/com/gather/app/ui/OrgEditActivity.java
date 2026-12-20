package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Organization;
import com.gather.app.data.TableOrganizations;

import java.util.Arrays;
import java.util.List;

/** Creates an organization, or shows its settings. People without the permission only see "leave". */
public class OrgEditActivity extends BaseActivity {
    private static final List<String> CATEGORIES = Arrays.asList("tech", "culture", "sport", "social", "business", "science", "education", "other");
    private static final List<String> VISIBILITIES = Arrays.asList("public", "hybrid", "private");
    private Organization org;
    private Form.Choice<String> category, visibility;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean creating = extra(Nav.ID) == null;
        if (!screen(R.layout.activity_org_edit, creating ? R.string.create_org : R.string.settings)) {
            return;
        }
        org = creating ? new Organization() : TableOrganizations.find(db(), me, extra(Nav.ID));
        if (org == null) {
            finish();
            return;
        }
        category = new Form.Choice<>(findViewById(R.id.category), CATEGORIES, c -> Labels.orgCategory(this, c));
        category.select(CATEGORIES.indexOf(org.category));
        visibility = new Form.Choice<>(findViewById(R.id.visibility), VISIBILITIES, v -> Labels.visibility(this, v));
        visibility.select(VISIBILITIES.indexOf(org.visibility));
        visibility.onChange(this::showHelp);
        showHelp();
        ((EditText) findViewById(R.id.name)).setText(org.name);
        ((EditText) findViewById(R.id.tagline)).setText(org.tagline);
        ((EditText) findViewById(R.id.description)).setText(org.description);
        ((EditText) findViewById(R.id.university)).setText(org.university);

        boolean manage = creating || TableOrganizations.can(db(), me, org.id, "org.manage");
        for (int id : new int[]{R.id.name_box, R.id.tagline_box, R.id.description_box, R.id.university_box, R.id.category_box, R.id.visibility_box}) {
            findViewById(id).setEnabled(manage);
        }
        show(R.id.save, manage);
        show(R.id.leave, !creating);
        click(R.id.save, this::save);
        click(R.id.leave, () -> confirm(R.string.leave_org, R.string.leave_org_text, R.string.leave_org,
                () -> saveAndClose(() -> actions.leave(org))));
        click(R.id.share_code, () -> share(getString(R.string.invitation_text, org.name, org.inviteCode)));
        click(R.id.new_code, () -> confirm(R.string.new_code, R.string.new_code_text, R.string.new_code,
                () -> act(() -> actions.newInviteCode(org))));
    }

    private void showHelp() { text(R.id.visibility_help, Labels.visibilityHelp(this, visibility.value())); }

    /** Only the code is refreshed: what the user is typing must not change under their fingers. */
    @Override
    protected void refresh() {
        Organization now = org == null ? null : TableOrganizations.find(db(), me, org.id);
        boolean visible = now != null && TableOrganizations.can(db(), me, org.id, "members.manage");
        show(R.id.code_card, visible);
        if (visible) {
            org.inviteCode = now.inviteCode;
            text(R.id.code, now.inviteCode == null ? getString(R.string.code_after_sync) : now.inviteCode);
            show(R.id.share_code, now.inviteCode != null);
        }
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        if (!Form.required(root, R.id.name, R.id.name_box)) {
            return;
        }
        org.name = Form.text(root, R.id.name);
        org.tagline = Form.text(root, R.id.tagline);
        org.description = Form.text(root, R.id.description);
        org.university = Form.text(root, R.id.university);
        org.category = category.value();
        org.visibility = visibility.value();
        boolean creating = org.version == 0;
        saveAndClose(() -> actions.saveOrganization(org));
        if (creating) {
            startActivity(Nav.org(this, org.id));
        }
    }
}
