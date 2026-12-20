package com.gather.app;

import android.app.Application;

import com.gather.app.notify.Notifier;
import com.gather.app.sync.SyncManager;

/** Created once when the app starts, before any screen. */
public class GatherApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Notifier.createChannels(this);
        SyncManager.get(this).watchNetwork();
    }
}
