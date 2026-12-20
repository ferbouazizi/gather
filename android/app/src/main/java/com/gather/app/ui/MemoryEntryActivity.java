package com.gather.app.ui;

import android.os.Bundle;
import android.widget.LinearLayout;

import com.gather.app.R;
import com.gather.app.data.Member;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.TableMemory;
import com.gather.app.data.TableOrganizations;
import com.gather.app.util.Rules;
import com.gather.app.util.Dates;
import com.gather.app.util.Images;

public class MemoryEntryActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_memory_entry, 0);
    }

    @Override
    protected void refresh() {
        MemoryEntry m = TableMemory.find(db(), extra(Nav.ID));
        if (m == null) {
            finish();
            return;
        }
        Images.show(findViewById(R.id.image), m.imageId);
        text(R.id.detail, Labels.memoryCategory(this, m.category) + " · " + Dates.fullDay(m.occurredAt));
        text(R.id.title, Labels.memoryTitle(this, m));
        text(R.id.result, Labels.memoryResult(this, m));
        text(R.id.body, m.description);
        text(R.id.author, getString(m.autoKind == null ? R.string.written_by : R.string.recorded_automatically, m.authorName));
        show(R.id.event, m.eventId != null);
        click(R.id.event, () -> startActivity(Nav.event(this, m.eventId)));
        LinearLayout people = findViewById(R.id.people);
        people.removeAllViews();
        for (Member p : m.people) {
            Rows.person(Rows.add(people, R.layout.row_item, null), p, Rules.shortName(p.university), null);
        }
        show(R.id.people_title, !m.people.isEmpty());
        Rows.hideIfEmpty(people);
        bar().getMenu().clear();
        // Automatic entries are the official record: nobody can rewrite or erase them.
        if (m.autoKind == null && TableOrganizations.can(db(), me, m.orgId, "memory.write")) {
            bar().getMenu().add(R.string.edit).setOnMenuItemClickListener(i -> {
                startActivity(Nav.edit(this, MemoryEditActivity.class, m.orgId, m.id));
                return true;
            });
            if (me.equals(m.authorId) || TableOrganizations.can(db(), me, m.orgId, "org.manage")) {
                bar().getMenu().add(R.string.delete).setOnMenuItemClickListener(i -> {
                    confirm(R.string.delete, R.string.delete_text, R.string.delete, () -> saveAndClose(() -> actions.deleteMemory(m)));
                    return true;
                });
            }
        }
    }
}
