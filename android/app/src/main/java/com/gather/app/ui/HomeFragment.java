package com.gather.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.Event;
import com.gather.app.data.Member;
import com.gather.app.data.Organization;
import com.gather.app.data.TableAnnouncements;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableTasks;
import com.gather.app.data.Task;
import com.gather.app.util.Async;
import com.gather.app.util.Dates;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.List;

/** Dashboard: what matters to me today, across all my organizations. */
public class HomeFragment extends BaseFragment {
    private final NextEvent nextEvent = new NextEvent();

    /** Everything the dashboard needs, read in one go in the background. */
    private static class Data {
        Member person;
        List<Organization> mine, waiting;
        List<Member> requests;
        List<Task> tasks = new ArrayList<>();
        List<Announcement> news;
        Event next;
    }

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override
    public void onViewCreated(@NonNull View v, Bundle state) {
        BaseActivity a = screen();
        v.findViewById(R.id.identity).setOnClickListener(x -> ((HomeActivity) a).select(R.id.tab_profile));
        v.findViewById(R.id.tasks_all).setOnClickListener(x -> ((HomeActivity) a).select(R.id.tab_tasks));
        v.findViewById(R.id.start_discover).setOnClickListener(x -> startActivity(Nav.section(a, Section.DISCOVER, null)));
        v.findViewById(R.id.start_create).setOnClickListener(x -> startActivity(new Intent(a, OrgEditActivity.class)));
        v.findViewById(R.id.start_code).setOnClickListener(x -> Dialogs.joinWithCode(a));
    }

    @Override
    protected void refresh() {
        String me = me();
        if (me == null) {
            return;
        }
        var db = db();
        Async.load(() -> {
            Data d = new Data();
            d.person = TableMembers.person(db, me);
            d.mine = TableOrganizations.mine(db, me);
            d.waiting = TableOrganizations.waiting(db, me);
            d.requests = TableMembers.requestsForMe(db, me);
            for (Task t : TableTasks.assignedTo(db, me)) {
                if (!t.isDone()) {
                    d.tasks.add(t);
                }
            }
            d.tasks.sort(Comparator.comparingLong(t -> t.dueAt == null ? Long.MAX_VALUE : t.dueAt));
            d.news = TableAnnouncements.list(db, null);
            d.next = NextEvent.firstUpcoming(TableEvents.list(db, me, null), true);
            return d;
        }, d -> {
            if (getView() != null && isAdded()) {
                draw(d);
            }
        });
    }

    private void draw(Data d) {
        View v = requireView();
        BaseActivity a = screen();
        String first = d.person == null ? "" : d.person.name.split(" ")[0];
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        Rows.text(v, R.id.today, Dates.fullDay(Dates.now()));
        Rows.text(v, R.id.greeting, getString(hour < 12 ? R.string.good_morning : hour < 18
                ? R.string.good_afternoon : R.string.good_evening, first));
        if (d.person != null) {
            Rows.avatar(find(R.id.avatar), d.person);
        }
        nextEvent.show(v, d.next, this::refresh);
        find(R.id.start).setVisibility(d.mine.isEmpty() ? View.VISIBLE : View.GONE);

        LinearLayout attention = find(R.id.attention);
        attention.removeAllViews();
        for (Organization o : d.waiting) {
            if ("invited".equals(o.myStatus)) {
                Rows.organization(Rows.add(attention, R.layout.row_item, () -> startActivity(Nav.preview(a, o.id))), o.name,
                        getString(R.string.invites_you), getString(R.string.answer));
            }
        }
        for (Member m : d.requests) {
            Organization o = d.mine.stream().filter(x -> x.id.equals(m.orgId)).findFirst().orElse(null);
            Rows.person(Rows.add(attention, R.layout.row_item, () -> startActivity(Nav.section(a, Section.MEMBERS, m.orgId))), m,
                    getString(R.string.wants_to_join, o == null ? "" : o.name), getString(R.string.answer));
        }
        card(R.id.attention_card, attention.getChildCount() > 0);

        LinearLayout tasks = find(R.id.tasks);
        tasks.removeAllViews();
        for (Task t : d.tasks.subList(0, Math.min(3, d.tasks.size()))) {
            View row = Rows.add(tasks, R.layout.row_task, () -> startActivity(Nav.task(a, t.id)));
            Rows.task(row, t, true, true, () -> a.act(() -> actions().setTaskStatus(t, "done")));
        }
        if (d.tasks.isEmpty()) {
            Rows.note(tasks, R.string.no_open_tasks);
        }
        card(R.id.tasks_card, !d.mine.isEmpty());

        LinearLayout news = find(R.id.news);
        news.removeAllViews();
        for (Announcement n : d.news.subList(0, Math.min(3, d.news.size()))) {
            Rows.announcement(Rows.add(news, R.layout.row_announcement, () -> startActivity(Nav.announcement(a, n.id))), n, true);
        }
        card(R.id.news_card, !d.news.isEmpty());
    }

    private void card(int id, boolean visible) { find(id).setVisibility(visible ? View.VISIBLE : View.GONE); }

    @Override
    public void onStop() {
        nextEvent.stop();
        super.onStop();
    }
}
