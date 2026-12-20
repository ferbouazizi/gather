package com.gather.app.ui;

import androidx.fragment.app.Fragment;

import com.gather.app.R;
import com.gather.app.ui.lists.AnnouncementsFragment;
import com.gather.app.ui.lists.CommitteesFragment;
import com.gather.app.ui.lists.DiscoverFragment;
import com.gather.app.ui.lists.EventsFragment;
import com.gather.app.ui.lists.MembersFragment;
import com.gather.app.ui.lists.MemoryFragment;
import com.gather.app.ui.lists.NoticesFragment;
import com.gather.app.ui.lists.ResourcesFragment;
import com.gather.app.ui.lists.SyncFragment;
import com.gather.app.ui.lists.TasksFragment;

import java.util.function.Supplier;

/** The list screens that SectionActivity can show. */
public enum Section {
    MEMBERS(R.string.members, MembersFragment::new),
    COMMITTEES(R.string.committees, CommitteesFragment::new),
    EVENTS(R.string.events, EventsFragment::new),
    TASKS(R.string.tasks, TasksFragment::new),
    ANNOUNCEMENTS(R.string.announcements, AnnouncementsFragment::new),
    MEMORY(R.string.memory, MemoryFragment::new),
    RESOURCES(R.string.resources, ResourcesFragment::new),
    DISCOVER(R.string.discover, DiscoverFragment::new),
    NOTICES(R.string.notifications, NoticesFragment::new),
    SYNC(R.string.sync_title, SyncFragment::new);

    public final int title;
    final Supplier<Fragment> create;

    Section(int title, Supplier<Fragment> create) {
        this.title = title;
        this.create = create;
    }
}
