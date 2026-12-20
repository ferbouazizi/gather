package com.gather.app.ui.lists;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.view.View;
import android.widget.EditText;

import com.gather.app.R;
import com.gather.app.data.Resource;
import com.gather.app.data.TableOrganizations;
import com.gather.app.data.TableResources;
import com.gather.app.ui.Dialogs;
import com.gather.app.ui.Form;
import com.gather.app.ui.Labels;
import com.gather.app.ui.Rows;
import com.gather.app.util.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Shared links: documents, templates, budgets, useful contacts. */
public class ResourcesFragment extends ListScreen<Resource> {
    private volatile boolean write;

    @Override
    protected int title() { return R.string.resources; }

    @Override
    protected int rowLayout() { return R.layout.row_item; }

    @Override
    protected List<Resource> load(SQLiteDatabase db, String me, String org) {
        write = TableOrganizations.can(db, me, org, "resources.write");
        return TableResources.list(db, org);
    }

    @Override
    protected int[] sorts() { return new int[]{R.string.sort_recent, R.string.sort_name}; }

    @Override
    protected Comparator<Resource> order(int s) {
        return s == 0 ? Comparator.comparingLong(r -> -r.createdAt) : Comparator.comparing(r -> r.title.toLowerCase());
    }

    @Override
    protected void bind(View row, Resource r, int position) {
        String host = Uri.parse(r.url).getHost();
        Rows.item(row, R.drawable.ic_link, r.title, (r.description.isEmpty() ? "" : r.description + "\n")
                + (host == null ? r.url : host), Labels.resourceCategory(requireContext(), r.category));
    }

    @Override
    protected boolean matches(Resource r, String s) {
        return Rules.contains(s, r.title, r.description, r.url, Labels.resourceCategory(requireContext(), r.category));
    }

    @Override
    protected String idOf(Resource r) { return r.id; }

    @Override
    protected void open(Resource r) {
        if (!write) {
            browse(r);
            return;
        }
        String[] choices = {getString(R.string.open_link), getString(R.string.edit), getString(R.string.delete)};
        new MaterialAlertDialogBuilder(requireContext()).setTitle(r.title).setItems(choices, (d, which) -> {
            if (which == 0) {
                browse(r);
            } else if (which == 1) {
                edit(r);
            } else {
                activity().confirm(R.string.delete, R.string.delete_text, R.string.delete,
                        () -> activity().act(() -> actions().deleteResource(r)));
            }
        }).show();
    }

    /** Implicit Intent: the user's own browser opens the link. */
    private void browse(Resource r) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.url)));
        } catch (ActivityNotFoundException e) {
            activity().message(getString(R.string.no_app));
        }
    }

    private void edit(Resource r) {
        View f = getLayoutInflater().inflate(R.layout.dialog_resource, null);
        ((EditText) f.findViewById(R.id.title)).setText(r.title);
        ((EditText) f.findViewById(R.id.url)).setText(r.url.isEmpty() ? "https://" : r.url);
        ((EditText) f.findViewById(R.id.description)).setText(r.description);
        List<String> codes = Arrays.asList(Resource.CATEGORIES);
        Form.Choice<String> category = new Form.Choice<>(f.findViewById(R.id.category), codes,
                c -> Labels.resourceCategory(requireContext(), c));
        category.select(codes.indexOf(r.category));
        Dialogs.form(activity(), r.version == 0 ? R.string.add_resource : R.string.edit, f, R.string.save, () -> {
            String url = Form.text(f, R.id.url);
            boolean ok = Form.check(f, R.id.url, R.id.url_box, url.matches("(?i)https?://\\S+\\.\\S+"), R.string.err_url);
            ok &= Form.required(f, R.id.title, R.id.title_box);
            if (ok) {
                r.title = Form.text(f, R.id.title);
                r.url = url;
                r.description = Form.text(f, R.id.description);
                r.category = category.value();
                activity().act(() -> actions().saveResource(r));
            }
            return ok;
        });
    }

    @Override
    protected int emptyText() { return R.string.empty_resources; }

    @Override
    protected int addLabel(SQLiteDatabase db, String me, String org) { return write ? R.string.add_resource : 0; }

    @Override
    protected void add() {
        Resource r = new Resource();
        r.orgId = org();
        edit(r);
    }
}
