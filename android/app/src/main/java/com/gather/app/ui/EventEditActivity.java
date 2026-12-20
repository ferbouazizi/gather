package com.gather.app.ui;

import android.Manifest;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.data.TableEvents;
import com.gather.app.util.Dates;
import com.gather.app.util.Gps;

import java.util.Map;

public class EventEditActivity extends BaseActivity {
    private final ImagePicker picture = new ImagePicker(this);
    private final ActivityResultLauncher<String[]> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::onPermission);
    private Event event;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean creating = extra(Nav.ID) == null;
        if (!screen(R.layout.activity_event_edit, creating ? R.string.new_event : R.string.edit)) {
            return;
        }
        event = creating ? new Event() : TableEvents.find(db(), me, extra(Nav.ID));
        if (event == null) {
            finish();
            return;
        }
        if (creating) {
            event.orgId = extra(Nav.ORG);
            event.startsAt = Form.daysFromNow(7, 14);
            event.endsAt = event.startsAt + 2 * 3600;
        }
        ((EditText) findViewById(R.id.title)).setText(event.title);
        ((EditText) findViewById(R.id.description)).setText(event.description);
        ((EditText) findViewById(R.id.location)).setText(event.location);
        ((EditText) findViewById(R.id.capacity)).setText(event.capacity == null ? "" : String.valueOf(event.capacity));
        ((CompoundButton) findViewById(R.id.open_to_all)).setChecked(event.openToAll);
        picture.connect(event.imageId);
        showPosition();
        showTimes();
        click(R.id.start_date, () -> Form.pickDate(this, event.startsAt, this::moveStart));
        click(R.id.start_time, () -> Form.pickTime(this, event.startsAt, this::moveStart));
        click(R.id.end_date, () -> Form.pickDate(this, event.endsAt, this::moveEnd));
        click(R.id.end_time, () -> Form.pickTime(this, event.endsAt, this::moveEnd));
        click(R.id.gps, () -> askLocation.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}));
        click(R.id.save, this::save);
    }

    /** Moving the start keeps the duration. */
    private void moveStart(long t) {
        event.endsAt += t - event.startsAt;
        event.startsAt = t;
        showTimes();
    }

    private void moveEnd(long t) {
        event.endsAt = t;
        showTimes();
        if (t < event.startsAt) {
            message(getString(R.string.err_end));
        }
    }

    private void showTimes() {
        label(R.id.start_date, Dates.date(event.startsAt));
        label(R.id.start_time, Dates.time(this, event.startsAt));
        label(R.id.end_date, Dates.date(event.endsAt));
        label(R.id.end_time, Dates.time(this, event.endsAt));
    }

    private void label(int id, String s) { ((Button) findViewById(id)).setText(s); }

    private void onPermission(Map<String, Boolean> answers) {
        if (!answers.containsValue(true)) {
            message(getString(R.string.gps_refused)); // the address typed by hand is enough
            return;
        }
        text(R.id.position, getString(R.string.gps_searching));
        Gps.current(this, here -> {
            if (here != null) {
                event.latitude = here.getLatitude();
                event.longitude = here.getLongitude();
            } else {
                message(getString(R.string.gps_unknown));
            }
            showPosition();
        });
    }

    private void showPosition() {
        text(R.id.position, event.latitude == null ? "" : getString(R.string.position_saved, event.latitude, event.longitude));
    }

    private void save() {
        View root = findViewById(android.R.id.content);
        if (!Form.required(root, R.id.title, R.id.title_box)) {
            return;
        }
        if (event.endsAt < event.startsAt) {
            message(getString(R.string.err_end));
            return;
        }
        event.title = Form.text(root, R.id.title);
        event.description = Form.text(root, R.id.description);
        event.location = Form.text(root, R.id.location);
        String seats = Form.text(root, R.id.capacity);
        event.capacity = seats.isEmpty() || Long.parseLong(seats) == 0 ? null : (Long) Long.parseLong(seats);
        event.openToAll = ((CompoundButton) findViewById(R.id.open_to_all)).isChecked();
        event.imageId = picture.imageId;
        saveAndClose(() -> {
            if (picture.isNew) {
                actions.uploadImage(event.imageId, event.orgId);
            }
            actions.saveEvent(event);
        });
    }
}
