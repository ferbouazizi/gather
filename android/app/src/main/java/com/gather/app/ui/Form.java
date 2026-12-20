package com.gather.app.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;

import com.gather.app.R;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.function.Function;
import java.util.function.LongConsumer;

/** Small tools shared by all the forms. */
public final class Form {
    private Form() { }

    public static String text(View root, int id) {
        return ((EditText) root.findViewById(id)).getText().toString().trim();
    }

    /** Shows the error under the field and moves there. Returns false so that callers can write "ok &= ...". */
    public static boolean check(View root, int field, int box, boolean valid, int error) {
        TextInputLayout layout = root.findViewById(box);
        layout.setError(valid ? null : layout.getContext().getString(error));
        if (!valid) {
            root.findViewById(field).requestFocus();
        }
        return valid;
    }

    public static boolean required(View root, int field, int box) {
        return check(root, field, box, !text(root, field).isEmpty(), R.string.err_required);
    }

    /** A drop-down list that remembers the chosen object, not only its text. */
    public static class Choice<T> {
        private final List<T> items;
        private final List<String> labels = new ArrayList<>();
        private final AutoCompleteTextView view;
        private int selected;
        private Runnable onChange = () -> { };

        public Choice(AutoCompleteTextView view, List<T> items, Function<T, String> label) {
            this.view = view;
            this.items = items;
            view.setSaveEnabled(false); // Android must not restore an old text next to another selected value
            for (T t : items) {
                labels.add(label.apply(t));
            }
            view.setAdapter(new ArrayAdapter<>(view.getContext(), android.R.layout.simple_list_item_1, labels));
            view.setOnItemClickListener((parent, row, position, id) -> {
                selected = position;
                onChange.run();
            });
            select(0);
        }

        public void select(int position) {
            selected = Math.max(0, position);
            if (!labels.isEmpty()) {
                view.setText(labels.get(selected), false);
            }
        }

        public T value() { return items.get(selected); }

        public int position() { return selected; }

        public void onChange(Runnable r) { onChange = r; }
    }

    /** Calendar dialog; keeps the hour of "current". Times are UTC seconds. */
    public static void pickDate(Context c, long current, LongConsumer chosen) {
        Calendar k = calendar(current);
        new DatePickerDialog(c, (v, y, m, d) -> {
            k.set(y, m, d);
            chosen.accept(k.getTimeInMillis() / 1000);
        }, k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH)).show();
    }

    public static void pickTime(Context c, long current, LongConsumer chosen) {
        Calendar k = calendar(current);
        new TimePickerDialog(c, (v, h, m) -> {
            k.set(Calendar.HOUR_OF_DAY, h);
            k.set(Calendar.MINUTE, m);
            chosen.accept(k.getTimeInMillis() / 1000);
        }, k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE), DateFormat.is24HourFormat(c)).show();
    }

    private static Calendar calendar(long seconds) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(seconds * 1000);
        k.set(Calendar.SECOND, 0);
        return k;
    }

    /** "days" from today, at a round hour. */
    public static long daysFromNow(int days, int hour) {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_MONTH, days);
        k.set(Calendar.HOUR_OF_DAY, hour);
        k.set(Calendar.MINUTE, 0);
        k.set(Calendar.SECOND, 0);
        return k.getTimeInMillis() / 1000;
    }
}
