package com.gather.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.MenuItem;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.data.Member;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.util.Rules;
import com.gather.app.util.Dates;
import com.gather.app.util.Gps;
import com.gather.app.util.Images;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** One event: live countdown (Timer), preparation (ProgressBar), registration, participants and attendance. */
public class EventActivity extends BaseActivity {
    private final Countdown countdown = new Countdown();
    private Event event;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_event, 0)) {
            return;
        }
        click(R.id.directions, this::directions);
        click(R.id.calendar, this::addToCalendar);
        click(R.id.share, () -> share(event.title + "\n" + Dates.fullDay(event.startsAt) + " · " + Dates.time(this, event.startsAt)
                + (event.location.isEmpty() ? "" : "\n" + event.location) + "\n\n" + event.description));
        click(R.id.add_task, () -> startActivity(Nav.edit(this, TaskEditActivity.class, event.orgId, null).putExtra(Nav.EVENT, event.id)));
        click(R.id.complete, () -> confirm(R.string.complete_event, R.string.complete_event_text, R.string.complete_event,
                () -> act(() -> actions.setEventStatus(event, "completed"))));
        click(R.id.cancel, () -> confirm(R.string.cancel_event, R.string.cancel_event_text, R.string.cancel_event,
                () -> act(() -> actions.setEventStatus(event, "cancelled"))));
    }

    @Override
    protected void refresh() {
        event = TableEvents.find(db(), me, extra(Nav.ID));
        if (event == null) {
            finish();
            return;
        }
        Event e = event;
        boolean manage = TableEvents.canManage(db(), me, e, "events.manage");
        long now = Dates.now();
        bar().getMenu().clear();
        if (manage && e.isPlanned()) {
            MenuItem edit = bar().getMenu().add(R.string.edit);
            edit.setIcon(R.drawable.ic_edit).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            edit.setOnMenuItemClickListener(i -> {
                startActivity(Nav.edit(this, EventEditActivity.class, e.orgId, e.id));
                return true;
            });
        }
        Images.show(findViewById(R.id.image), e.imageId);
        text(R.id.org, e.orgName);
        text(R.id.title, e.title);
        boolean sameDay = Dates.date(e.startsAt).equals(Dates.date(e.endsAt));
        text(R.id.when, Dates.fullDay(e.startsAt) + "\n" + Dates.time(this, e.startsAt) + " – "
                + (sameDay ? Dates.time(this, e.endsAt) : Dates.dayAndTime(this, e.endsAt)));
        text(R.id.where, e.location);
        text(R.id.about, e.description);
        show(R.id.directions, e.latitude != null || !e.location.isEmpty());
        show(R.id.calendar, !e.isOver(now));
        showDistance(e);
        showCountdown(e, now);
        showRegistration(e, now);
        showPreparation(e);
        showOrganizers(e, manage);
        showPeople(e, now);
        show(R.id.complete, manage && e.isPlanned() && e.startsAt <= now);
        show(R.id.cancel, manage && e.isPlanned());
    }

    private void showCountdown(Event e, long now) {
        TextView view = findViewById(R.id.countdown);
        countdown.stop();
        if (!e.isPlanned() || now >= e.endsAt) {
            text(R.id.countdown_label, "");
            view.setText("cancelled".equals(e.status) ? R.string.cancelled : "completed".equals(e.status) ? R.string.completed : R.string.ended);
        } else if (now < e.startsAt) {
            text(R.id.countdown_label, getString(R.string.starts_in));
            countdown.start(view, e.startsAt, this::refresh);
        } else {
            text(R.id.countdown_label, getString(R.string.ends_in));
            countdown.start(view, e.endsAt, this::refresh);
        }
    }

    private void showRegistration(Event e, long now) {
        MaterialButton b = findViewById(R.id.register);
        show(R.id.register, !e.isOver(now));
        b.setText(e.iAmRegistered ? R.string.unregister : e.isFull() ? R.string.full : R.string.register);
        b.setEnabled(e.iAmRegistered || !e.isFull());
        // Registering is the main action. Cancelling stays discreet, and an organizer is not expected to register.
        boolean quiet = e.iAmRegistered || (e.iOrganize && !e.isFull());
        b.setBackgroundTintList(ColorStateList.valueOf(getColor(quiet ? R.color.white : e.isFull() ? R.color.mist : R.color.blue)));
        b.setTextColor(getColor(quiet ? R.color.blue : e.isFull() ? R.color.muted : R.color.white));
        b.setStrokeColorResource(R.color.line);
        b.setStrokeWidth(quiet ? 3 : 0);
        b.setOnClickListener(v -> act(() -> actions.register(e, !e.iAmRegistered)));
        text(R.id.seats, e.isOver(now) ? "" : e.capacity == null
                ? getResources().getQuantityString(R.plurals.registered_count, e.registered, e.registered)
                : getString(R.string.seats, e.registered, e.capacity));
    }

    /** Readiness = finished preparation tasks / all preparation tasks. */
    private void showPreparation(Event e) {
        show(R.id.ready_title, !e.guest); // the work of the team is not shown to visitors
        show(R.id.ready, !e.guest);
        Rows.bar(findViewById(R.id.ready), e.tasksTotal == 0 ? getString(R.string.no_tasks_yet)
                        : getString(R.string.tasks_of, e.tasksDone, e.tasksTotal), e.tasksDone, e.tasksTotal,
                e.tasksTotal == 0 ? "" : e.readiness() + " %");
        LinearLayout box = findViewById(R.id.tasks);
        box.removeAllViews();
        for (Task t : TableTasks.ofEvent(db(), e.id)) {
            boolean mine = me.equals(t.assigneeId);
            Runnable toggle = mine || TableTasks.canManage(db(), me, t)
                    ? () -> act(() -> actions.setTaskStatus(t, t.isDone() ? "todo" : "done")) : null;
            Rows.task(Rows.add(box, R.layout.row_task, () -> startActivity(Nav.task(this, t.id))), t, mine, false, toggle);
        }
        Rows.hideIfEmpty(box);
        show(R.id.add_task, e.isPlanned() && TableEvents.canManage(db(), me, e, "tasks.manage"));
    }

    /** The people in charge. They manage this event without being administrators, and are not counted as participants. */
    private void showOrganizers(Event e, boolean manage) {
        List<Member> organizers = TableMembers.organizers(db(), e.id);
        LinearLayout box = findViewById(R.id.organizers);
        box.removeAllViews();
        for (Member m : organizers) {
            Runnable remove = manage && e.isPlanned() ? () -> Dialogs.person(this, m, getString(R.string.organizer))
                    .setNegativeButton(R.string.close, null)
                    .setPositiveButton(R.string.remove_organizer, (d, w) -> act(() -> actions.setOrganizer(e, m, false))).show() : null;
            Rows.person(Rows.add(box, R.layout.row_item, remove), m, Rules.shortName(m.university), me.equals(m.userId) ? getString(R.string.you) : null);
        }
        Rows.hideIfEmpty(box);
        show(R.id.organizers_title, !organizers.isEmpty() || manage);
        show(R.id.add_organizer, manage && e.isPlanned());
        click(R.id.add_organizer, () -> {
            List<Member> others = new ArrayList<>();
            for (Member m : TableMembers.active(db(), e.orgId)) {
                if (organizers.stream().noneMatch(o -> o.userId.equals(m.userId))) {
                    others.add(m);
                }
            }
            new MaterialAlertDialogBuilder(this).setTitle(R.string.add_organizer)
                    .setItems(others.stream().map(m -> m.name).toArray(String[]::new),
                            (d, i) -> act(() -> actions.setOrganizer(e, others.get(i), true))).show();
        });
    }

    private void showPeople(Event e, long now) {
        LinearLayout box = findViewById(R.id.people);
        box.removeAllViews();
        show(R.id.people_title, !e.guest);
        if (e.guest) { // a visitor sees how many people registered, not who
            text(R.id.people_note, "");
            Rows.hideIfEmpty(box);
            return;
        }
        boolean may = TableEvents.canManage(db(), me, e, "attendance.record");
        boolean record = may && e.startsAt <= now
                && !"cancelled".equals(e.status);
        List<Member> people = TableMembers.participants(db(), e.id);
        text(R.id.people_note, people.isEmpty() ? getString(R.string.nobody_yet) : record ? getString(R.string.tap_attendance)
                : e.startsAt > now && may ? getString(R.string.attendance_later) : "");
        for (Member m : people) {
            boolean came = m.status.equals("attended");
            Rows.person(Rows.add(box, R.layout.row_item, record ? () -> act(() -> actions.setAttendance(e, m, !came)) : null),
                    m, Rules.shortName(m.university), came ? getString(R.string.present) : e.startsAt <= now && record ? getString(R.string.absent) : null);
        }
        Rows.hideIfEmpty(box);
    }

    /** GPS bonus: distance between me and the event, only if the permission was already given. */
    private void showDistance(Event e) {
        if (e.latitude == null || e.longitude == null
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Gps.current(this, here -> {
            if (here != null && !isDestroyed() && e == event) {
                float[] meters = new float[1];
                Location.distanceBetween(here.getLatitude(), here.getLongitude(), e.latitude, e.longitude, meters);
                String distance = meters[0] < 1000 ? getString(R.string.meters, Math.round(meters[0] / 10) * 10)
                        : getString(R.string.kilometers, meters[0] / 1000);
                text(R.id.where, (e.location.isEmpty() ? "" : e.location + "\n") + getString(R.string.distance, distance));
            }
        });
    }

    /** Implicit Intent "geo:": any map application can answer. */
    private void directions() {
        String place = Uri.encode(event.location.isEmpty() ? event.title : event.location);
        Uri geo = event.latitude == null ? Uri.parse("geo:0,0?q=" + place)
                : Uri.parse("geo:" + event.latitude + "," + event.longitude + "?q=" + event.latitude + "," + event.longitude + "(" + place + ")");
        openOutside(new Intent(Intent.ACTION_VIEW, geo));
    }

    private void addToCalendar() {
        openOutside(new Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, event.title)
                .putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startsAt * 1000)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endsAt * 1000));
    }

    @Override
    protected void onStop() {
        countdown.stop();
        super.onStop();
    }
}
