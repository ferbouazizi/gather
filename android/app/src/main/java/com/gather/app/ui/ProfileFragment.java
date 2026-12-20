package com.gather.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.gather.app.R;
import com.gather.app.data.Actions;
import com.gather.app.data.Member;
import com.gather.app.data.Organization;
import com.gather.app.data.Session;
import com.gather.app.data.SyncQueue;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableNotices;
import com.gather.app.data.TableOrganizations;
import com.gather.app.sync.Account;
import com.gather.app.util.Async;
import com.gather.app.util.Dates;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ProfileFragment extends BaseFragment {
    private final ImagePicker picker = new ImagePicker(this, this::screen, true, this::savePhoto);
    private boolean hasPhoto;

    public ProfileFragment() { super(R.layout.fragment_profile); }

    @Override
    public void onViewCreated(@NonNull View v, Bundle state) {
        v.findViewById(R.id.change_photo).setOnClickListener(x -> changePhoto());
        v.findViewById(R.id.logout).setOnClickListener(x -> askLogout());
    }

    private void changePhoto() {
        List<String> choices = new ArrayList<>(Arrays.asList(getString(R.string.choose_picture), getString(R.string.take_photo)));
        if (hasPhoto) {
            choices.add(getString(R.string.remove_photo));
        }
        new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.profile_picture)
                .setItems(choices.toArray(new String[0]), (d, which) -> {
                    if (which == 0) {
                        picker.fromGallery();
                    } else if (which == 1) {
                        picker.fromCamera();
                    } else {
                        savePhoto(null);
                    }
                }).show();
    }

    /** Works offline too: the picture waits in the queue, then goes to the server. */
    private void savePhoto(String imageId) {
        if (isAdded()) {
            Actions actions = actions();
            screen().act(() -> actions.setAvatar(imageId));
        }
    }

    @Override
    protected void refresh() {
        String me = me();
        if (me == null) {
            return;
        }
        View v = requireView();
        BaseActivity a = screen();
        Member m = TableMembers.person(db(), me);
        if (m != null) {
            hasPhoto = m.avatarId != null;
            View avatar = find(R.id.avatar);
            ((TextView) avatar.findViewById(R.id.monogram)).setTextSize(30);
            Rows.avatar(avatar, m);
            Rows.text(v, R.id.name, m.name);
            Rows.text(v, R.id.detail, m.email + (m.university.isEmpty() ? "" : "\n" + m.university));
            Rows.text(v, R.id.bio, m.bio);
        }
        LinearLayout mine = find(R.id.mine);
        mine.removeAllViews();
        for (Organization o : TableOrganizations.mine(db(), me)) {
            Rows.organization(Rows.add(mine, R.layout.row_item, () -> startActivity(Nav.org(a, o.id))), o);
        }
        find(R.id.mine_card).setVisibility(mine.getChildCount() == 0 ? View.GONE : View.VISIBLE);
        long last = new Session(a).lastSync();
        LinearLayout links = find(R.id.links);
        links.removeAllViews();
        Rows.section(links, R.drawable.ic_edit, R.string.edit_profile, "", () -> startActivity(new Intent(a, ProfileEditActivity.class)));
        Rows.section(links, R.drawable.ic_bell, R.string.notifications, String.valueOf(TableNotices.unread(db())),
                () -> startActivity(Nav.section(a, Section.NOTICES, null)));
        Rows.section(links, R.drawable.ic_settings, R.string.preferences, "", () -> startActivity(new Intent(a, PreferencesActivity.class)));
        Rows.section(links, R.drawable.ic_sync, R.string.sync_title, last == 0 ? "" : Dates.ago(a, last),
                () -> startActivity(Nav.section(a, Section.SYNC, null)));
    }

    private void askLogout() {
        boolean unsent = !SyncQueue.all(db()).isEmpty();
        screen().confirm(R.string.log_out, unsent ? R.string.logout_unsent : R.string.logout_text, R.string.log_out, () -> {
            BaseActivity a = screen();
            Async.run(() -> Account.logout(a), () -> a.startActivity(new Intent(a, WelcomeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)));
        });
    }
}
