package com.gather.app.ui;

import android.os.Bundle;
import android.widget.CompoundButton;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.gather.app.R;
import com.gather.app.data.Preferences;
import com.gather.app.data.TableNotices;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Arrays;
import java.util.List;

public class PreferencesActivity extends BaseActivity {
    private static final List<Integer> HOURS = Arrays.asList(1, 2, 6, 12, 24, 48);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!screen(R.layout.activity_preferences, 0)) {
            return;
        }
        Preferences p = TableNotices.preferences(db());
        CompoundButton tasks = findViewById(R.id.tasks), events = findViewById(R.id.events), news = findViewById(R.id.announcements);
        tasks.setChecked(p.tasks);
        events.setChecked(p.events);
        news.setChecked(p.announcements);
        Form.Choice<Integer> reminder = new Form.Choice<>(findViewById(R.id.reminder), HOURS,
                h -> getResources().getQuantityString(R.plurals.hours_before, h, h));
        reminder.select(HOURS.indexOf(p.reminderHours));
        click(R.id.language, this::chooseLanguage);
        click(R.id.save, () -> {
            p.tasks = tasks.isChecked();
            p.events = events.isChecked();
            p.announcements = news.isChecked();
            p.reminderHours = reminder.value();
            saveAndClose(() -> actions.savePreferences(p));
        });
    }

    private void chooseLanguage() {
        String[] names = {getString(R.string.language_phone), "English", "Français"};
        String[] codes = {"", "en", "fr"};
        new MaterialAlertDialogBuilder(this).setTitle(R.string.language).setItems(names, (d, i) ->
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(codes[i]))).show();
    }
}
