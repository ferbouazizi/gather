package com.gather.app.notify;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;

import com.gather.app.data.Event;
import com.gather.app.data.GatherDb;
import com.gather.app.data.Session;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableNotices;
import com.gather.app.util.Dates;

import java.util.HashSet;
import java.util.Set;

/** One alarm per event I attend or organize, some hours before it starts. Works offline. */
public final class Reminders {
    private Reminders() { }

    private static PendingIntent alarm(Context c, String eventId) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction("reminder").putExtra("id", eventId);
        return PendingIntent.getBroadcast(c, eventId.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static SharedPreferences planned(Context c) {
        return c.getSharedPreferences("reminders", Context.MODE_PRIVATE);
    }

    /** Recalculates all alarms from SQLite. Called after each change: dates and registrations move. */
    public static synchronized void plan(Context c) {
        cancelAll(c);
        String me = new Session(c).userId();
        if (me == null) {
            return;
        }
        SQLiteDatabase db = GatherDb.get(c).getReadableDatabase();
        if (!TableNotices.preferences(db).events) {
            return;
        }
        long now = Dates.now();
        long before = TableNotices.preferences(db).reminderHours * 3600L;
        Set<String> ids = new HashSet<>();
        for (Event e : TableEvents.myUpcoming(db, me, now)) {
            if (e.startsAt - before > now) {
                // Not exact to the minute: no special permission needed, and kinder to the battery.
                c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        (e.startsAt - before) * 1000, alarm(c, e.id));
                ids.add(e.id);
            }
        }
        planned(c).edit().putStringSet("ids", ids).apply();
    }

    public static synchronized void cancelAll(Context c) {
        for (String id : planned(c).getStringSet("ids", new HashSet<>())) {
            c.getSystemService(AlarmManager.class).cancel(alarm(c, id));
        }
        planned(c).edit().clear().apply();
    }
}
