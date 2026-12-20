package com.gather.app.data;

import com.gather.app.util.Rules;

import java.util.Comparator;
import java.util.UUID;

public class Event {
    public String id = UUID.randomUUID().toString();
    public String orgId, orgName, title = "", description = "", location = "", status = "planned", imageId;
    public Double latitude, longitude;
    public long startsAt, endsAt;
    public Long capacity;
    /** True: any student may register, not only the members of the organization. */
    public boolean openToAll;
    public int version;
    // Calculated from the other tables
    public int registered, attended, tasksTotal, tasksDone;
    public boolean iAmRegistered;
    /** Organizing and attending are two different relationships (two tables): one never implies the other. */
    public boolean iOrganize;
    /** I am a visitor: the server tells me how many people registered, not who. */
    public boolean guest;

    /** Has not started yet. A cancelled event is never "upcoming". */
    public boolean isUpcoming(long now) { return isPlanned() && startsAt > now; }

    /** Has ended. An event in progress is neither upcoming nor past: it only appears under "All". */
    public boolean isPast(long now) { return endsAt < now || "completed".equals(status); }

    /** Order of an agenda: what is coming first, nearest first; then what is over, most recent first. */
    public static Comparator<Event> agenda(long now) {
        return (a, b) -> {
            boolean past = a.isPast(now);
            if (past != b.isPast(now)) {
                return past ? 1 : -1;
            }
            return past ? Long.compare(b.startsAt, a.startsAt) : Long.compare(a.startsAt, b.startsAt);
        };
    }

    public boolean isPlanned() { return "planned".equals(status); }

    public boolean isOver(long now) { return endsAt < now || !isPlanned(); }

    public boolean isFull() { return capacity != null && registered >= capacity; }

    /** Event readiness: finished preparation tasks / all preparation tasks. */
    public int readiness() { return Rules.percent(tasksDone, tasksTotal); }

    @Override
    public String toString() { return title; }
}
