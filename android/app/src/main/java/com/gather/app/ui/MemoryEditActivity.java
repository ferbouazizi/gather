package com.gather.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.data.Member;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableMemory;
import com.gather.app.util.Dates;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Writes a moment of the organization's history. */
public class MemoryEditActivity extends BaseActivity {
    private final ImagePicker picture = new ImagePicker(this);
    private final List<String> people = new ArrayList<>(); // ids of the people mentioned
    private MemoryEntry entry;
    private Form.Choice<String> category;
    private Form.Choice<Event> event;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean creating = extra(Nav.ID) == null;
        if (!screen(R.layout.activity_memory_edit, creating ? R.string.add_memory : R.string.edit)) {
            return;
        }
        entry = creating ? new MemoryEntry() : TableMemory.find(db(), extra(Nav.ID));
        if (entry == null) {
            finish();
            return;
        }
        if (creating) {
            entry.orgId = extra(Nav.ORG);
            entry.occurredAt = Dates.now();
        }
        for (Member m : entry.people) {
            people.add(m.userId);
        }
        ((EditText) findViewById(R.id.title)).setText(entry.title);
        ((EditText) findViewById(R.id.description)).setText(entry.description);
        List<String> codes = Arrays.asList(MemoryEntry.CATEGORIES);
        category = new Form.Choice<>(findViewById(R.id.category), codes, c -> Labels.memoryCategory(this, c));
        category.select(codes.indexOf(entry.category));
        List<Event> events = new ArrayList<>();
        events.add(null);
        events.addAll(TableEvents.list(db(), me, entry.orgId));
        event = new Form.Choice<>(findViewById(R.id.event), events, e -> e == null ? getString(R.string.none) : e.title);
        for (int i = 1; i < events.size(); i++) {
            if (events.get(i).id.equals(entry.eventId)) {
                event.select(i);
            }
        }
        picture.connect(entry.imageId);
        showDate();
        showPeople();
        click(R.id.date, () -> Form.pickDate(this, entry.occurredAt, t -> {
            entry.occurredAt = t;
            showDate();
        }));
        click(R.id.people, this::choosePeople);
        click(R.id.save, this::save);
    }

    private void showDate() { ((Button) findViewById(R.id.date)).setText(Dates.fullDay(entry.occurredAt)); }

    private void showPeople() {
        ((Button) findViewById(R.id.people)).setText(people.isEmpty() ? getString(R.string.people_involved)
                : getResources().getQuantityString(R.plurals.people_count, people.size(), people.size()));
    }

    /** Former members stay in the list: they are part of the history. */
    private void choosePeople() {
        List<Member> all = new ArrayList<>();
        for (Member m : TableMembers.all(db(), entry.orgId)) {
            if (m.status.equals("active") || m.status.equals("left")) {
                all.add(m);
            }
        }
        String[] names = all.stream().map(m -> m.name).toArray(String[]::new);
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < checked.length; i++) {
            checked[i] = people.contains(all.get(i).userId);
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.people_involved)
                .setMultiChoiceItems(names, checked, (d, i, on) -> checked[i] = on)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    people.clear();
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            people.add(all.get(i).userId);
                        }
                    }
                    showPeople();
                }).show();
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        if (!Form.required(root, R.id.title, R.id.title_box)) {
            return;
        }
        entry.title = Form.text(root, R.id.title);
        entry.description = Form.text(root, R.id.description);
        entry.category = category.value();
        entry.eventId = event.value() == null ? null : event.value().id;
        entry.imageId = picture.imageId;
        saveAndClose(() -> {
            if (picture.isNew) {
                actions.uploadImage(entry.imageId, entry.orgId);
            }
            actions.saveMemory(entry, people);
        });
    }
}
