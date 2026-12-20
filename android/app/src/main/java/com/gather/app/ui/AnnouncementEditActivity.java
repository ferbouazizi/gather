package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.TableAnnouncements;

public class AnnouncementEditActivity extends BaseActivity {
    private Announcement item;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean creating = extra(Nav.ID) == null;
        if (!screen(R.layout.activity_announcement_edit, creating ? R.string.new_announcement : R.string.edit)) {
            return;
        }
        item = creating ? new Announcement() : TableAnnouncements.find(db(), extra(Nav.ID));
        if (item == null) {
            finish();
            return;
        }
        if (creating) {
            item.orgId = extra(Nav.ORG);
        }
        ((EditText) findViewById(R.id.title)).setText(item.title);
        ((EditText) findViewById(R.id.body)).setText(item.body);
        ((CompoundButton) findViewById(R.id.important)).setChecked(item.important);
        click(R.id.save, this::save);
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        boolean ok = Form.required(root, R.id.body, R.id.body_box);
        ok &= Form.required(root, R.id.title, R.id.title_box);
        if (!ok) {
            return;
        }
        item.title = Form.text(root, R.id.title);
        item.body = Form.text(root, R.id.body);
        item.important = ((CompoundButton) findViewById(R.id.important)).isChecked();
        saveAndClose(() -> actions.saveAnnouncement(item));
    }
}
