package com.gather.app.ui;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.LinearLayout;

import com.gather.app.R;
import com.gather.app.data.Announcement;
import com.gather.app.data.Event;
import com.gather.app.data.MemoryEntry;
import com.gather.app.data.Organization;
import com.gather.app.data.TableAnnouncements;
import com.gather.app.data.TableCommittees;
import com.gather.app.data.TableEvents;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableMemory;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableResources;
import com.gather.app.data.TableTasks;
import com.gather.app.util.Dates;

import java.util.List;

/** Workspace of one organization: overview, and the door to all its sections. */
public class OrgActivity extends BaseActivity {
    private final NextEvent nextEvent = new NextEvent();
    private String id;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_org, 0)) {
            return;
        }
        id = extra(Nav.ID);
        MenuItem settings = bar().getMenu().add(R.string.settings);
        settings.setIcon(R.drawable.ic_settings).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        settings.setOnMenuItemClickListener(i -> {
            startActivity(Nav.edit(this, OrgEditActivity.class, id, id));
            return true;
        });
    }

    private void open(Section s) { startActivity(Nav.section(this, s, id)); }

    @Override
    protected void refresh() {
        Organization o = TableOrganizations.find(db(), me, id);
        if (o == null || !o.isMine()) { // left, removed, or deleted meanwhile
            finish();
            return;
        }
        text(R.id.name, o.name);
        Rows.mark(findViewById(R.id.mark), o.name);
        text(R.id.tagline, o.university.isEmpty() ? o.tagline : (o.tagline.isEmpty() ? "" : o.tagline + "\n") + o.university);
        text(R.id.detail, Labels.role(this, o.myRole) + " · " + Labels.visibility(this, o.visibility) + " · "
                + Labels.orgCategory(this, o.category));
        text(R.id.about, o.description);
        show(R.id.about_title, !o.description.isEmpty());

        List<Event> events = TableEvents.list(db(), me, id);
        nextEvent.show(findViewById(android.R.id.content), NextEvent.firstUpcoming(events, false), this::refresh);
        List<MemoryEntry> memory = TableMemory.list(db(), id);
        List<Announcement> news = TableAnnouncements.list(db(), id);
        int open = (int) TableTasks.ofOrg(db(), id).stream().filter(t -> !t.isDone()).count();
        int upcoming = (int) events.stream().filter(e -> e.isUpcoming(Dates.now())).count();

        LinearLayout box = findViewById(R.id.sections);
        box.removeAllViews();
        Rows.section(box, R.drawable.ic_memory, R.string.memory, count(memory.size()), () -> open(Section.MEMORY));
        Rows.section(box, R.drawable.ic_events, R.string.events, count(upcoming), () -> open(Section.EVENTS));
        Rows.section(box, R.drawable.ic_tasks, R.string.tasks, count(open), () -> open(Section.TASKS));
        Rows.section(box, R.drawable.ic_orgs, R.string.members, count(TableMembers.active(db(), id).size()), () -> open(Section.MEMBERS));
        Rows.section(box, R.drawable.ic_committee, R.string.committees, count(TableCommittees.of(db(), id).size()), () -> open(Section.COMMITTEES));
        Rows.section(box, R.drawable.ic_megaphone, R.string.announcements, count(news.size()), () -> open(Section.ANNOUNCEMENTS));
        Rows.section(box, R.drawable.ic_link, R.string.resources, count(TableResources.list(db(), id).size()), () -> open(Section.RESOURCES));
        if (TableOrganizations.can(db(), me, id, "insights.view")) {
            Rows.section(box, R.drawable.ic_insights, R.string.insights, "",
                    () -> startActivity(Nav.edit(this, InsightsActivity.class, id, id)));
        }

        LinearLayout past = findViewById(R.id.memory);
        past.removeAllViews();
        for (MemoryEntry m : memory.subList(0, Math.min(2, memory.size()))) {
            Rows.memory(Rows.add(past, R.layout.row_memory, () -> startActivity(Nav.memory(this, m.id))), m, true);
        }
        show(R.id.memory_title, !memory.isEmpty());
        Rows.hideIfEmpty(past);

        LinearLayout latest = findViewById(R.id.news);
        latest.removeAllViews();
        for (Announcement a : news.subList(0, Math.min(2, news.size()))) {
            Rows.announcement(Rows.add(latest, R.layout.row_announcement, () -> startActivity(Nav.announcement(this, a.id))), a, false);
        }
        show(R.id.news_title, !news.isEmpty());
        Rows.hideIfEmpty(latest);
    }

    private static String count(int n) { return n == 0 ? "" : String.valueOf(n); }

    @Override
    protected void onStop() {
        nextEvent.stop();
        super.onStop();
    }
}
