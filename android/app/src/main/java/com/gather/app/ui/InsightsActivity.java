package com.gather.app.ui;

import android.os.Bundle;
import android.widget.LinearLayout;

import com.gather.app.R;
import com.gather.app.data.Insights;
import com.gather.app.util.Async;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;

import java.util.List;

public class InsightsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(R.layout.activity_insights, 0);
    }

    @Override
    protected void refresh() {
        var db = db();
        String org = extra(Nav.ID);
        Async.load(() -> Insights.of(db, org, Dates.now()), this::draw);
    }

    private void draw(Insights s) {
        text(R.id.members, String.valueOf(s.members));
        text(R.id.members_label, getString(R.string.members_new, s.newMembers));
        text(R.id.events, String.valueOf(s.eventsHeld));
        Rows.bar(findViewById(R.id.rate), getString(R.string.came_of_registered), s.attendanceRate, 100,
                s.eventsHeld == 0 ? getString(R.string.nothing_yet) : s.attendanceRate + " %");
        Rows.bar(findViewById(R.id.tasks), s.tasksLate == 0 ? getString(R.string.all_tasks)
                        : getResources().getQuantityString(R.plurals.all_tasks_late, s.tasksLate, s.tasksLate), s.tasksDone, s.tasksTotal,
                s.tasksTotal == 0 ? getString(R.string.nothing_yet) : Rules.percent(s.tasksDone, s.tasksTotal) + " %");
        bars(R.id.attendance, s.attendance);
        bars(R.id.committees, s.committees);
        LinearLayout people = findViewById(R.id.contributors);
        people.removeAllViews();
        int best = s.contributors.isEmpty() ? 0 : s.contributors.get(0).part;
        for (Insights.Bar b : s.contributors) {
            Rows.bar(Rows.add(people, R.layout.row_bar, null), b.label, b.part, best, String.valueOf(b.part));
        }
    }

    private void bars(int box, List<Insights.Bar> bars) {
        LinearLayout l = findViewById(box);
        l.removeAllViews();
        for (Insights.Bar b : bars) {
            Rows.bar(Rows.add(l, R.layout.row_bar, null), b);
        }
    }
}
