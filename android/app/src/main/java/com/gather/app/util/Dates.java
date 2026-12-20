package com.gather.app.util;

import android.content.Context;
import android.text.format.DateFormat;
import android.text.format.DateUtils;

import com.gather.app.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Times are stored as UTC seconds everywhere; this class turns them into text in the phone's language. */
public final class Dates {
    private Dates() { }

    public static long now() {
        return System.currentTimeMillis() / 1000;
    }

    private static String format(String skeleton, long seconds) {
        Locale l = Locale.getDefault();
        return new SimpleDateFormat(DateFormat.getBestDateTimePattern(l, skeleton), l).format(new Date(seconds * 1000));
    }

    public static String day(long t) { return format("EEEdMMM", t); }

    public static String fullDay(long t) { return format("EEEEdMMMMyyyy", t); }

    public static String date(long t) { return format("dMMMyyyy", t); }

    public static String dayNumber(long t) { return format("d", t); }

    public static String month(long t) { return format("MMM", t); }

    public static String time(Context c, long t) {
        return DateFormat.getTimeFormat(c).format(new Date(t * 1000));
    }

    public static String dayAndTime(Context c, long t) { return day(t) + " · " + time(c, t); }

    public static String ago(Context c, long t) {
        if (Math.abs(now() - t) < 60) {
            return c.getString(R.string.just_now);
        }
        return DateUtils.getRelativeTimeSpanString(t * 1000, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
    }

    public static int year(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t * 1000);
        return c.get(Calendar.YEAR);
    }

    /** "3 d 04 h 12 min 09 s": the text shown by the countdown timers. */
    public static String countdown(Context c, long seconds) {
        long s = Math.max(0, seconds);
        return s >= 86400
                ? c.getString(R.string.countdown_days, s / 86400, s % 86400 / 3600, s % 3600 / 60, s % 60)
                : c.getString(R.string.countdown_hours, s / 3600, s % 3600 / 60, s % 60);
    }
}
