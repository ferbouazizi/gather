package com.gather.app.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Reads a cursor by column name, and turns a whole cursor into a list of objects. */
final class Sql {
    private Sql() { }

    static String text(Cursor c, String column) { return c.getString(c.getColumnIndexOrThrow(column)); }

    static long num(Cursor c, String column) { return c.getLong(c.getColumnIndexOrThrow(column)); }

    static int integer(Cursor c, String column) { return c.getInt(c.getColumnIndexOrThrow(column)); }

    static boolean flag(Cursor c, String column) { return integer(c, column) != 0; }

    static Long numOrNull(Cursor c, String column) {
        int i = c.getColumnIndexOrThrow(column);
        return c.isNull(i) ? null : (Long) c.getLong(i);
    }

    static Double realOrNull(Cursor c, String column) {
        int i = c.getColumnIndexOrThrow(column);
        return c.isNull(i) ? null : (Double) c.getDouble(i);
    }

    /** args replace the "?" of the query: values are never glued into the SQL text. */
    static <T> List<T> list(SQLiteDatabase db, String sql, Function<Cursor, T> read, String... args) {
        List<T> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                list.add(read.apply(c));
            }
        }
        return list;
    }

    static <T> T first(SQLiteDatabase db, String sql, Function<Cursor, T> read, String... args) {
        List<T> list = list(db, sql, read, args);
        return list.isEmpty() ? null : list.get(0);
    }

    static int number(SQLiteDatabase db, String sql, String... args) {
        Integer n = first(db, sql, c -> c.getInt(0), args);
        return n == null ? 0 : n;
    }
}
