/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;

/**
 * Persistent system application that watches the LineageOS lid-state broadcast
 * (emitted by PhoneWindowManager for SW_LID) and drives the cover clock.
 */
public class CoverClockApp extends Application {

    private static final String TAG = "CoverClock";

    /** Broadcast by PhoneWindowManager#sendLidChangeBroadcast(). */
    public static final String ACTION_LID_STATE_CHANGED =
            "lineageos.intent.action.LID_STATE_CHANGED";
    public static final String EXTRA_LID_STATE =
            "lineageos.intent.extra.LID_STATE";

    public static final int LID_CLOSED = 0;
    public static final int LID_OPEN = 1;

    /** WindowManagerFuncs.LID_BEHAVIOR_LOCK */
    private static final int LID_BEHAVIOR_LOCK = 2;

    private BroadcastReceiver mLidReceiver;
    private long mLastCloseAt = -10000L;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "application created");

        ensureLidBehavior();

        mLidReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || !ACTION_LID_STATE_CHANGED.equals(intent.getAction())) {
                    return;
                }
                final int state = intent.getIntExtra(EXTRA_LID_STATE, -1);
                Log.i(TAG, "lid state changed: " + state);
                if (state == LID_CLOSED) {
                    onLidClosed();
                } else if (state == LID_OPEN) {
                    onLidOpened();
                }
            }
        };
        registerReceiver(mLidReceiver, new IntentFilter(ACTION_LID_STATE_CHANGED));
    }

    /**
     * The stock behaviour locks the device when the lid is closed and leaves the
     * screen on until the watch animation is over.  Android 11 expresses this as
     * Settings.Global.LID_BEHAVIOR; LID_BEHAVIOR_SLEEP would blank the panel
     * before the clock can be drawn, so force LOCK.
     */
    private void ensureLidBehavior() {
        try {
            int current = Settings.Global.getInt(getContentResolver(),
                    Settings.Global.LID_BEHAVIOR, 0);
            if (current != LID_BEHAVIOR_LOCK) {
                Settings.Global.putInt(getContentResolver(),
                        Settings.Global.LID_BEHAVIOR, LID_BEHAVIOR_LOCK);
                Log.i(TAG, "lid_behavior " + current + " -> " + LID_BEHAVIOR_LOCK);
            }
        } catch (Throwable t) {
            Log.w(TAG, "unable to set lid behavior", t);
        }
    }

    private boolean isCoverClockEnabled() {
        final boolean watchOn = Settings.System.getInt(getContentResolver(),
                "premium_watch_switch_onoff", 1) == 1;
        final boolean autoLock = Settings.System.getInt(getContentResolver(),
                "sub_lcd_auto_lock", 1) == 1;
        return watchOn && autoLock;
    }

    private void onLidClosed() {
        final long now = SystemClock.elapsedRealtime();
        if (now - mLastCloseAt < 800L) {
            Log.i(TAG, "duplicate lid-close ignored");
            return;
        }
        mLastCloseAt = now;

        if (!isCoverClockEnabled()) {
            Log.i(TAG, "cover clock disabled by settings");
            return;
        }

        // Turn the panel on first: the kernel already switched the DSI to the
        // outer 1080p panel, so whatever we draw lands on the outside screen.
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm != null && !pm.isInteractive()) {
                pm.wakeUp(SystemClock.uptimeMillis(), "coverclock:lid");
            }
        } catch (Throwable t) {
            Log.w(TAG, "wakeUp failed", t);
        }

        Intent intent = new Intent(this, CoverClockActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            startActivity(intent);
        } catch (Throwable t) {
            Log.e(TAG, "unable to start cover clock", t);
        }
    }

    private void onLidOpened() {
        CoverClockActivity.dismiss("lid-open");
    }
}
