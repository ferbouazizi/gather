package com.gather.app.ui;

import android.os.Bundle;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.TableAnnouncements;
import com.gather.app.data.TableOrganizations;
import com.gather.app.util.Dates;

public class AnnouncementActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_announcement, 0);
    }

    @Override
    protected void refresh() {
        Announcement a = TableAnnouncements.find(db(), extra(Nav.ID));
        if (a == null) {
            finish();
            return;
        }
        text(R.id.detail, (a.important ? getString(R.string.important) + " · " : "") + a.orgName + "\n" + a.authorName + " · "
                + Dates.dayAndTime(this, a.createdAt));
        text(R.id.title, a.title);
        text(R.id.body, a.body);
        bar().getMenu().clear();
        bar().getMenu().add(R.string.share).setOnMenuItemClickListener(i -> {
            share(a.title + "\n\n" + a.body);
            return true;
        });
        if (TableOrganizations.can(db(), me, a.orgId, "announcements.publish")) {
            bar().getMenu().add(R.string.edit).setOnMenuItemClickListener(i -> {
                startActivity(Nav.edit(this, AnnouncementEditActivity.class, a.orgId, a.id));
                return true;
            });
            bar().getMenu().add(R.string.delete).setOnMenuItemClickListener(i -> {
                confirm(R.string.delete, R.string.delete_text, R.string.delete, () -> saveAndClose(() -> actions.deleteAnnouncement(a)));
                return true;
            });
        }
    }
}
