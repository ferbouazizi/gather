package com.gather.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.Event;
import com.gather.app.data.Insights;
import com.gather.app.data.Member;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.Organization;
import com.gather.app.data.Task;
import com.gather.app.util.Dates;
import com.gather.app.util.Images;
import com.gather.app.util.Rules;

import java.util.ArrayList;
import java.util.List;

/** Fills the reusable row layouts. The same row looks the same in a ListView and on a detail screen. */
public final class Rows {
    private Rows() { }

    public static void text(View row, int id, CharSequence s) {
        TextView v = row.findViewById(id);
        v.setText(s);
        v.setVisibility(s == null || s.length() == 0 ? View.GONE : View.VISIBLE);
    }

    /** row_item.xml with an icon. */
    public static void item(View row, int icon, String title, String detail, String tag) {
        text(row, R.id.title, title);
        text(row, R.id.detail, detail);
        text(row, R.id.tag, tag);
        row.findViewById(R.id.monogram).setVisibility(View.GONE);
        ImageView image = row.findViewById(R.id.icon);
        image.setVisibility(View.VISIBLE);
        image.setImageResource(icon);
    }

    /** row_item.xml for a person: profile picture, or initials. The same everywhere in the app. */
    public static void person(View row, Member m, String detail, String tag) {
        text(row, R.id.title, m.name);
        text(row, R.id.detail, detail);
        text(row, R.id.tag, tag);
        avatar(row, m);
    }

    /** avatar.xml, or the left part of row_item.xml. The initials stay visible until the picture is ready. */
    public static void avatar(View box, Member m) {
        ((TextView) box.findViewById(R.id.monogram)).setText(Rules.initials(m.name));
        Images.show(box.findViewById(R.id.photo), m.avatarId);
    }

    /** row_item.xml for an organization: name, and "role or category · members". */
    public static void organization(View row, Organization o) {
        Context c = row.getContext();
        String members = c.getResources().getQuantityString(R.plurals.members_count, o.memberCount, o.memberCount);
        boolean mine = o.isMine();
        organization(row, o.name, mine ? Labels.orgCategory(c, o.category) + " · " + members
                        : (o.tagline.isEmpty() ? "" : o.tagline + "\n") + Labels.orgCategory(c, o.category) + " · " + members,
                mine ? Labels.role(c, o.myRole) : "pending".equals(o.myStatus) ? c.getString(R.string.requested)
                        : "invited".equals(o.myStatus) ? c.getString(R.string.invited) : null);
    }

    public static void organization(View row, String name, String detail, String tag) {
        text(row, R.id.title, name);
        text(row, R.id.detail, detail);
        text(row, R.id.tag, tag);
        mark(row.findViewById(R.id.monogram), name);
    }

    /** Square sign of an organization. The colour is calculated from the name, so it is the same on every phone. */
    public static void mark(TextView view, String name) {
        int[] tones = {R.color.blue, R.color.blue_deep, R.color.blue_sky, R.color.blue_violet};
        view.setText(Rules.mark(name));
        view.setTextColor(view.getContext().getColor(R.color.white));
        view.setBackgroundResource(R.drawable.org_mark);
        view.setBackgroundTintList(ColorStateList.valueOf(view.getContext().getColor(tones[Math.floorMod(name.hashCode() / 7, tones.length)])));
    }

    public static void event(View row, Event e, boolean withOrg) {
        Context c = row.getContext();
        text(row, R.id.day, Dates.dayNumber(e.startsAt));
        text(row, R.id.month, Dates.month(e.startsAt));
        text(row, R.id.title, e.title);
        text(row, R.id.detail, Dates.time(c, e.startsAt) + (e.location.isEmpty() ? "" : " · " + e.location)
                + (withOrg ? "\n" + e.orgName : ""));
        boolean over = e.isOver(Dates.now());
        List<String> state = new ArrayList<>();
        if ("cancelled".equals(e.status)) {
            state.add(c.getString(R.string.cancelled));
        } else if ("completed".equals(e.status) && !e.guest) {
            state.add(c.getResources().getQuantityString(R.plurals.attended, e.attended, e.attended));
        } else if (over) {
            state.add(c.getString(e.guest ? R.string.ended : R.string.to_complete));
        } else {
            if (e.iOrganize) {
                state.add(c.getString(R.string.you_organize));
            }
            if (e.iAmRegistered) {
                state.add(c.getString(R.string.registered));
            }
            if (e.tasksTotal > 0) {
                state.add(c.getString(R.string.ready_percent, e.readiness()));
            }
        }
        text(row, R.id.state, String.join(" · ", state));
        ((TextView) row.findViewById(R.id.state)).setTextColor(c.getColor(
                "cancelled".equals(e.status) ? R.color.red_text : R.color.blue));
        ProgressBar bar = row.findViewById(R.id.ready);
        bar.setVisibility(over || e.tasksTotal == 0 ? View.GONE : View.VISIBLE);
        bar.setProgress(e.readiness());
        row.setAlpha("cancelled".equals(e.status) ? 0.65f : 1f);
    }

    /** onToggle null = the box only shows the state. */
    public static void task(View row, Task t, boolean mine, boolean withOrg, Runnable onToggle) {
        Context c = row.getContext();
        TextView title = row.findViewById(R.id.title);
        title.setText(t.title);
        title.setPaintFlags(t.isDone() ? title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        title.setTextColor(c.getColor(t.isDone() ? R.color.muted : R.color.ink));
        StringBuilder d = new StringBuilder();
        if (t.dueAt != null && !t.isDone()) {
            d.append(t.isLate(Dates.now()) ? c.getString(R.string.late_since, Dates.day(t.dueAt)) : Dates.day(t.dueAt));
        }
        String who = withOrg ? t.orgName : mine ? c.getString(R.string.you)
                : t.assigneeName == null ? c.getString(R.string.unassigned) : t.assigneeName;
        d.append(d.length() > 0 ? " · " : "").append(who);
        text(row, R.id.detail, d);
        ((TextView) row.findViewById(R.id.detail)).setTextColor(
                c.getColor(t.isLate(Dates.now()) ? R.color.red_text : R.color.muted));
        text(row, R.id.tag, t.isDone() ? null : "doing".equals(t.status) ? Labels.status(c, t.status)
                : t.priority == 3 ? Labels.priority(c, 3) : null);
        boolean doing = "doing".equals(t.status);
        TextView tag = row.findViewById(R.id.tag);
        tag.setTextColor(c.getColor(doing ? R.color.blue : R.color.red_text));
        tag.setBackgroundTintList(ColorStateList.valueOf(c.getColor(doing ? R.color.blue_soft : R.color.red_soft)));
        CheckBox box = row.findViewById(R.id.done);
        box.setChecked(t.isDone());
        box.setEnabled(onToggle != null);
        box.setContentDescription(c.getString(R.string.mark_done) + ", " + t.title);
        box.setOnClickListener(onToggle == null ? null : v -> onToggle.run());
    }

    public static void announcement(View row, Announcement a, boolean withOrg) {
        Context c = row.getContext();
        row.findViewById(R.id.tag).setVisibility(a.important ? View.VISIBLE : View.GONE);
        text(row, R.id.detail, (withOrg ? a.orgName : a.authorName) + " · " + Dates.ago(c, a.createdAt));
        text(row, R.id.title, a.title);
        text(row, R.id.body, a.body.replaceAll("\\s+", " ")); // excerpt on continuous lines
    }

    public static void memory(View row, MemoryEntry m, boolean showYear) {
        Context c = row.getContext();
        TextView year = row.findViewById(R.id.year);
        year.setText(String.valueOf(Dates.year(m.occurredAt)));
        year.setVisibility(showYear ? View.VISIBLE : View.GONE);
        text(row, R.id.day, Dates.dayNumber(m.occurredAt) + " " + Dates.month(m.occurredAt));
        text(row, R.id.category, Labels.memoryCategory(c, m.category));
        text(row, R.id.title, Labels.memoryTitle(c, m));
        text(row, R.id.body, m.description);
        text(row, R.id.result, Labels.memoryResult(c, m));
        boolean highlight = "achievement".equals(m.category) || "milestone".equals(m.category);
        row.findViewById(R.id.dot).setBackgroundTintList(ColorStateList.valueOf(
                c.getColor(highlight ? R.color.blue : R.color.blue_light)));
        Images.show(row.findViewById(R.id.image), m.imageId);
    }

    /** A bar with its figures. max 0 = nothing to measure yet. */
    public static void bar(View row, String label, int part, int max, String number) {
        text(row, R.id.label, label);
        text(row, R.id.number, number);
        ((ProgressBar) row.findViewById(R.id.value)).setProgress(Rules.percent(part, max));
    }

    public static void bar(View row, Insights.Bar b) {
        bar(row, b.label, b.part, b.total, b.total == 0 ? row.getContext().getString(R.string.nothing_yet)
                : b.part + " / " + b.total);
    }

    /** Adds a row to a vertical box, with a thin line above all but the first. */
    public static View add(LinearLayout box, int layout, Runnable onClick) {
        if (box.getChildCount() > 0 && layout != R.layout.row_memory) { // the timeline must not be cut
            View line = new View(box.getContext());
            line.setBackgroundColor(box.getContext().getColor(R.color.line));
            box.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2));
        }
        View row = LayoutInflater.from(box.getContext()).inflate(layout, box, false);
        if (layout == R.layout.row_item || layout == R.layout.row_task || layout == R.layout.row_event
                || layout == R.layout.row_announcement || layout == R.layout.row_memory) {
            row.setPadding(0, row.getPaddingTop(), 0, row.getPaddingBottom()); // the panel already has margins
            TypedValue touch = new TypedValue();
            box.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, touch, true);
            row.setBackgroundResource(onClick == null ? 0 : touch.resourceId); // and its own border
        }
        if (onClick != null) {
            row.setOnClickListener(v -> onClick.run());
        }
        box.addView(row);
        return row;
    }

    /** A panel without content would be an empty frame. */
    public static void hideIfEmpty(LinearLayout box) {
        box.setVisibility(box.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    /** One line of text in a box, for "nothing here yet". */
    public static void note(LinearLayout box, int text) {
        TextView v = new TextView(box.getContext(), null, 0, R.style.Text_Meta);
        v.setText(text);
        v.setPadding(0, 36, 0, 36);
        box.addView(v);
    }

    public static View section(LinearLayout box, int icon, int label, String count, Runnable onClick) {
        View row = add(box, R.layout.row_section, onClick);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        text(row, R.id.label, row.getContext().getString(label));
        ((TextView) row.findViewById(R.id.count)).setText(count); // stays in place even when empty: it pushes the arrow
        row.findViewById(R.id.chevron).setVisibility(onClick == null ? View.GONE : View.VISIBLE);
        return row;
    }
}
