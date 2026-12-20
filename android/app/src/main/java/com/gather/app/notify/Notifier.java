package com.gather.app.notify;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.gather.app.R;
import com.gather.app.data.Notice;
import com.gather.app.data.Preferences;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Nav;

/** Android notifications, in three channels that the user can mute separately. */
public final class Notifier {
    private static final String TASKS = "tasks", EVENTS = "events", NEWS = "news";

    private Notifier() { }

    public static void createChannels(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(TASKS, c.getString(R.string.tasks), NotificationManager.IMPORTANCE_DEFAULT));
        m.createNotificationChannel(new NotificationChannel(EVENTS, c.getString(R.string.events), NotificationManager.IMPORTANCE_HIGH));
        m.createNotificationChannel(new NotificationChannel(NEWS, c.getString(R.string.channel_news), NotificationManager.IMPORTANCE_DEFAULT));
    }

    /** Shows a server notification, if the user's preferences allow this kind. */
    public static void show(Context c, Notice n, Preferences p) {
        String channel = n.type.startsWith("task") ? TASKS : n.type.startsWith("event") ? EVENTS : NEWS;
        if ((channel.equals(TASKS) && !p.tasks) || (channel.equals(EVENTS) && !p.events)
                || (n.type.equals("announcement") && !p.announcements)) {
            return;
        }
        post(c, channel, n.id.hashCode(), n.orgName == null ? c.getString(R.string.app_name) : n.orgName,
                Labels.notice(c, n), Nav.forNotice(c, n));
    }

    public static void reminder(Context c, String eventId, String title, String when) {
        post(c, EVENTS, eventId.hashCode(), c.getString(R.string.reminder_title, title), when, Nav.event(c, eventId));
    }

    private static void post(Context c, String channel, int id, String title, String text, Intent open) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return; // the user said no; the notification centre inside the app still shows everything
        }
        PendingIntent tap = PendingIntent.getActivity(c, id, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(NotificationManager.class).notify(id, new NotificationCompat.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_bell).setColor(c.getColor(R.color.blue))
                .setContentTitle(title).setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(tap).setAutoCancel(true).build());
    }
}
