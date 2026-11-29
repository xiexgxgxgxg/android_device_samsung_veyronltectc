/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.app.Application;
import android.content.Intent;
import android.util.Log;

/**
 * Persistent privileged application.  Its only job is to keep the
 * {@link CoverClockService} alive so that the PhoneWindowManager broadcast
 * START_WATCH is always handled, including right after boot.
 */
public class CoverClockApp extends Application {

    private static final String TAG = "CoverClock";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            startService(new Intent(this, CoverClockService.class));
        } catch (Throwable t) {
            Log.e(TAG, "unable to start CoverClockService", t);
        }
    }
}
