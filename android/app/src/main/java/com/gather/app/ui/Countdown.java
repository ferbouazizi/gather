package com.gather.app.ui;

import android.os.CountDownTimer;
import android.widget.TextView;

import com.gather.app.util.Dates;

/**
 * Live countdown to an event: a CountDownTimer wakes up every second and rewrites the text.
 * stop() must be called when the screen disappears, otherwise the timer would keep running for nothing.
 */
public class Countdown {
    private CountDownTimer timer;

    /** @param target UTC seconds; @param onEnd runs when zero is reached while the screen is open */
    public void start(TextView view, long target, Runnable onEnd) {
        stop();
        long remaining = target * 1000 - System.currentTimeMillis();
        timer = new CountDownTimer(remaining, 1000) {
            @Override
            public void onTick(long millisLeft) {
                view.setText(Dates.countdown(view.getContext(), millisLeft / 1000));
            }

            @Override
            public void onFinish() {
                view.setText(Dates.countdown(view.getContext(), 0));
                onEnd.run();
            }
        }.start();
    }

    public void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
