/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;

import java.lang.ref.WeakReference;

/**
 * Full-screen analog clock shown when the folder lid is closed.
 *
 * Lifecycle mirrors the stock PremiumWatch activity: shown on top of the
 * keyguard, kept on screen for a few seconds, then the device is put back to
 * sleep (which is what actually "locks" it).
 */
public class CoverClockActivity extends Activity {

    private static final String TAG = "CoverClock";

    /** How long the clock stays on screen, stock uses 5000 ms. */
    private static final long SHOW_TIMEOUT_MS = 5000L;

    private static WeakReference<CoverClockActivity> sInstance =
            new WeakReference<>(null);

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private WatchView mWatchView;
    private boolean mDismissing;
    private boolean mSlept;

    private final Runnable mTimeout = new Runnable() {
        @Override
        public void run() {
            dismissInternal("timeout", true);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.i(TAG, "onCreate");

        setShowWhenLocked(true);
        setTurnScreenOn(true);

        // Starting from a dozing (AOD) state does not necessarily wake the
        // panel, make sure it is really on before the animation starts.
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm != null && !pm.isInteractive()) {
                pm.wakeUp(SystemClock.uptimeMillis(), "coverclock:show");
            }
        } catch (Throwable t) {
            Log.w(TAG, "wakeUp failed", t);
        }

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        getWindow().setAttributes(lp);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));

        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        mWatchView = new WatchView(this);
        setContentView(mWatchView);
        mWatchView.playEnter();

        sInstance = new WeakReference<>(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.i(TAG, "onNewIntent");
        mHandler.removeCallbacks(mTimeout);
        mHandler.postDelayed(mTimeout, SHOW_TIMEOUT_MS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.i(TAG, "onResume");
        if (mWatchView != null) {
            mWatchView.setRunning(true);
        }
        mHandler.removeCallbacks(mTimeout);
        mHandler.postDelayed(mTimeout, SHOW_TIMEOUT_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.i(TAG, "onPause dismissing=" + mDismissing);
        if (mWatchView != null) {
            mWatchView.setRunning(false);
        }
        if (!mDismissing && !isInteractive()) {
            // The screen was turned off by something else; do not keep a
            // stale clock around.  A pause caused by the keyguard while the
            // panel is still on is ignored, the timeout handles that case.
            mHandler.removeCallbacks(mTimeout);
            finishAndRemoveTask();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.i(TAG, "onDestroy");
        mHandler.removeCallbacks(mTimeout);
        if (sInstance.get() == this) {
            sInstance = new WeakReference<>(null);
        }
    }

    /** Called by the app when the lid is opened. */
    static void dismiss(String reason) {
        final CoverClockActivity activity = sInstance.get();
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                activity.dismissInternal(reason, false);
            }
        });
    }

    private void dismissInternal(String reason, boolean sleep) {
        if (mDismissing) {
            return;
        }
        mDismissing = true;
        Log.i(TAG, "dismiss: " + reason + " sleep=" + sleep);
        mHandler.removeCallbacks(mTimeout);
        if (mWatchView == null) {
            finishAndRemoveTask();
            return;
        }
        final boolean doSleep = sleep;
        mWatchView.playExit(new Runnable() {
            @Override
            public void run() {
                if (doSleep) {
                    goToSleep();
                }
                finishAndRemoveTask();
            }
        });
    }

    /**
     * Stock sends PAUSE_WATCH and PhoneWindowManager then calls goToSleep();
     * we hold DEVICE_POWER ourselves, so ask the power manager directly.
     */
    private void goToSleep() {
        if (mSlept) {
            return;
        }
        mSlept = true;
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm != null) {
                pm.goToSleep(SystemClock.uptimeMillis(),
                        PowerManager.GO_TO_SLEEP_REASON_LID_SWITCH,
                        PowerManager.GO_TO_SLEEP_FLAG_NO_DOZE);
                Log.i(TAG, "goToSleep requested");
            }
        } catch (Throwable t) {
            Log.w(TAG, "goToSleep failed", t);
        }
    }

    private boolean isInteractive() {
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            return pm == null || pm.isInteractive();
        } catch (Throwable t) {
            return true;
        }
    }

    @Override
    public void onBackPressed() {
        // Swallow: the clock is not dismissible with back, like the stock one.
    }
}
