package com.gather.app.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.location.LocationManagerCompat;

import java.util.function.Consumer;

/** Current position with Android's own LocationManager (no Google service needed). */
public final class Gps {
    private Gps() { }

    /** The caller must already hold the location permission. Answers null when the position is unknown. */
    @SuppressLint("MissingPermission")
    public static void current(Context c, Consumer<Location> done) {
        LocationManager m = c.getSystemService(LocationManager.class);
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                if (m.isProviderEnabled(provider)) {
                    LocationManagerCompat.getCurrentLocation(m, provider, (android.os.CancellationSignal) null, c.getMainExecutor(), done::accept);
                    return;
                }
            } catch (SecurityException e) {
                // Only the approximate position was allowed: try the next provider.
            }
        }
        done.accept(null);
    }
}
