package com.gather.app.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Work in the background, result on the screen's thread.
 * Same idea as the course's AsyncTask (doInBackground / onPostExecute), which Android has deprecated.
 */
public final class Async {
    private static final ExecutorService BACKGROUND = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Async() { }

    public static <T> void load(Supplier<T> inBackground, Consumer<T> onScreen) {
        BACKGROUND.execute(() -> {
            T result = inBackground.get();
            MAIN.post(() -> onScreen.accept(result));
        });
    }

    public static void run(Runnable inBackground, Runnable onScreen) {
        BACKGROUND.execute(() -> {
            inBackground.run();
            MAIN.post(onScreen);
        });
    }

    public static void onScreen(Runnable r) {
        MAIN.post(r);
    }
}
