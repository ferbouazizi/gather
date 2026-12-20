package com.gather.app.ui;

import android.view.View;
import android.widget.TextView;

import com.gather.app.R;
import com.gather.app.data.Event;
import com.gather.app.util.Dates;

import java.util.List;

/** The blue card "next event", with its live countdown (next_event.xml). */
class NextEvent {
    private final Countdown countdown = new Countdown();

    static Event firstUpcoming(List<Event> events, boolean onlyMine) {
        for (Event e : events) { // already sorted by date
            if (e.isPlanned() && e.startsAt > Dates.now() && (!onlyMine || e.iAmRegistered || e.iOrganize)) {
                return e;
            }
        }
        return null;
    }

    void show(View root, Event e, Runnable onEnd) {
        View card = root.findViewById(R.id.next);
        card.setVisibility(e == null ? View.GONE : View.VISIBLE);
        if (e == null) {
            countdown.stop();
            return;
        }
        Rows.text(card, R.id.next_org, e.orgName);
        Rows.text(card, R.id.next_title, e.title);
        Rows.text(card, R.id.next_when, Dates.dayAndTime(root.getContext(), e.startsAt)
                + (e.location.isEmpty() ? "" : "\n" + e.location));
        countdown.start((TextView) card.findViewById(R.id.next_countdown), e.startsAt, onEnd);
        card.setOnClickListener(v -> v.getContext().startActivity(Nav.event(v.getContext(), e.id)));
    }

    void stop() { countdown.stop(); }
}
