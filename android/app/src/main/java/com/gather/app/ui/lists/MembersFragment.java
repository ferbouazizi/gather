package com.gather.app.ui.lists;

import android.database.sqlite.SQLiteDatabase;
import android.view.View;

import com.gather.app.R;
import com.gather.app.data.Member;
import com.gather.app.data.TableMembers;
import com.gather.app.data.TableOrganizations;
import com.gather.app.ui.Dialogs;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Rows;
import com.gather.app.util.Dates;
import com.gather.app.util.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** People of the organization. Managers also see requests and invitations, and can act on each person. */
public class MembersFragment extends ListScreen<Member> {
    private volatile boolean manage, assign;

    @Override
    protected int title() { return R.string.members; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Member> load(SQLiteDatabase db, String me, String org) {
        manage = TableOrganizations.can(db, me, org, "members.manage");
        assign = TableOrganizations.can(db, me, org, "roles.assign");
        return TableMembers.all(db, org);
    }

    @Override
    protected int[] filters() {
        return new int[]{R.string.all, R.string.team, R.string.requests, R.string.invitations, R.string.former};
    }

    @Override
    protected boolean passes(Member m, int f) {
        switch (f) {
            case 0: return m.status.equals("active") || m.status.equals("pending");
            case 1: return m.status.equals("active") && !m.roleId.equals("member");
            case 2: return m.status.equals("pending");
            case 3: return m.status.equals("invited");
            default: return m.status.equals("left");
        }
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_role, R.string.sort_name, R.string.sort_recent}; }

    @Override
    protected Comparator<Member> order(int s) {
        Comparator<Member> byName = Comparator.comparing(m -> m.name.toLowerCase());
        return s == 0 ? Comparator.comparingInt(MembersFragment::rank).thenComparing(byName)
                : s == 1 ? byName : Comparator.comparingLong(m -> -m.createdAt);
    }

    private static int rank(Member m) {
        return m.status.equals("pending") ? 0 : m.roleId.equals("admin") ? 1 : m.roleId.equals("leader") ? 2 : 3;
    }

    @Override
    protected String subtitle(List<Member> items) {
        int n = (int) items.stream().filter(m -> m.status.equals("active")).count();
        return getResources().getQuantityString(R.plurals.members_count, n, n);
    }

    @Override
    protected void bind(View row, Member m, int position) {
        String detail = m.status.equals("pending") ? getString(R.string.asked_on, Dates.date(m.createdAt))
                : m.status.equals("invited") ? getString(R.string.invited_on, Dates.date(m.createdAt))
                : m.status.equals("left") ? getString(R.string.former)
                : m.joinedAt == null ? Rules.shortName(m.university) : getString(R.string.member_since, Dates.date(m.joinedAt));
        Rows.person(row, m, detail, m.status.equals("pending") ? getString(R.string.answer)
                : m.status.equals("active") && !m.roleId.equals("member") ? Labels.role(requireContext(), m.roleId) : null);
    }

    @Override
    protected boolean matches(Member m, String s) { return Rules.contains(s, m.name, m.email, m.university); }

    /** Details of the person, and the actions my role allows. */
    @Override
    protected void open(Member m) {
        MaterialAlertDialogBuilder d = Dialogs.person(activity(), m,
                m.status.equals("active") ? Labels.role(requireContext(), m.roleId) : null);
        if (manage && m.status.equals("pending")) {
            d.setPositiveButton(R.string.accept, (x, w) -> activity().act(() -> actions().decideRequest(m, true)))
                    .setNegativeButton(R.string.decline, (x, w) -> activity().act(() -> actions().decideRequest(m, false)));
        } else if (m.status.equals("active") && !m.userId.equals(me()) && (manage || assign)) {
            d.setPositiveButton(R.string.change, (x, w) -> change(m)).setNegativeButton(R.string.close, null);
        } else if (manage && m.status.equals("invited")) {
            d.setPositiveButton(R.string.cancel_invitation, (x, w) -> activity().act(() -> actions().removeMember(m)))
                    .setNegativeButton(R.string.close, null);
        } else {
            d.setPositiveButton(R.string.close, null);
        }
        d.show();
    }

    private void change(Member m) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (assign) {
            for (String role : new String[]{"admin", "leader", "member"}) {
                if (!role.equals(m.roleId)) {
                    labels.add(getString(R.string.make_role, Labels.role(requireContext(), role)));
                    actions.add(() -> activity().act(() -> actions().setRole(m, role)));
                }
            }
        }
        if (manage) {
            labels.add(getString(R.string.remove_member));
            actions.add(() -> activity().confirm(R.string.remove_member, R.string.remove_member_text, R.string.remove_member,
                    () -> activity().act(() -> actions().removeMember(m))));
        }
        new MaterialAlertDialogBuilder(requireContext()).setTitle(m.name)
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run()).show();
    }

    @Override
    protected int emptyText() { return R.string.empty_members; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) { return manage ? R.string.invite : 0; }

    @Override
    protected void add() {
        Dialogs.input(activity(), R.string.invite, R.string.email, "", email -> {
            if (Rules.validEmail(email)) {
                activity().act(() -> actions().invite(org(), email));
                activity().message(getString(R.string.invite_queued));
            } else {
                activity().message(getString(R.string.err_email));
            }
        });
    }
}
