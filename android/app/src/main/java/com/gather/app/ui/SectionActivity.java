package com.gather.app.ui;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.gather.app.R;
import com.gather.app.data.Organization;
import com.gather.app.data.TableOrganizations;

/** Shows one list screen (Section) of one organization, or of "my GATHER" when there is no organization. */
public class SectionActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_section, 0)) {
            return;
        }
        Section s = Section.valueOf(extra(Nav.SECTION));
        String org = extra(Nav.ORG);
        Organization o = org == null ? null : TableOrganizations.find(db(), me, org);
        bar().setTitle(o == null ? "" : o.name);
        if (state == null) {
            Fragment f = s.create.get();
            Bundle b = new Bundle();
            b.putString(Nav.ORG, org);
            f.setArguments(b);
            getSupportFragmentManager().beginTransaction().replace(R.id.content, f).commit();
        }
    }
}
