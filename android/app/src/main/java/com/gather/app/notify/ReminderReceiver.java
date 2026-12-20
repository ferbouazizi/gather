package com.gather.app.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.gather.app.data.Event;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.data.TableEvents;
import com.gather.app.util.Dates;

/** Receives the alarm of an event, and the "phone restarted" message (alarms are lost at restart). */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String me = new Session(c).userId();
        if (me == null) {
            return;
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Reminders.plan(c);
            return;
        }
        String id = intent.getStringExtra("id");
        Event e = id == null ? null : TableEvents.find(GatherDb.get(c).getReadableDatabase(), me, id);
        if (e != null && e.isPlanned() && (e.iAmRegistered || e.iOrganize)) { // still true now?
            Notifier.reminder(c, e.id, e.title, Dates.dayAndTime(c, e.startsAt)
                    + (e.location.isEmpty() ? "" : " · " + e.location));
        }
    }
}
