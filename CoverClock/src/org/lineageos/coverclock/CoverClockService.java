/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.service.WatchService).
 */

package org.lineageos.coverclock;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.UserManager;
import android.os.PowerManager;
import android.util.Log;

import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.util.WeatherRepository;

/**
 * Always-running service that turns START_WATCH into the watch activity.  The
 * stock implementation also shows a placeholder over the IME; that part is not
 * needed here because the cover panel has no IME.
 */
public class CoverClockService extends Service {

    private static final String TAG = "CoverClockService";
    private static final String ACTION_REFRESH_WEATHER =
            "org.lineageos.coverclock.REFRESH_WEATHER";
    private static final long WEATHER_REFRESH_MS = 3L * 60L * 60L * 1000L;

    private PowerManager.WakeLock mWakeLock;
    private boolean mReceiverRegistered;
    private boolean mUnlockReceiverRegistered;
    private boolean mSetupDone;
    private final Handler mHandler = new Handler();
    private final Runnable mWeatherRefresh = new Runnable() {
        @Override
        public void run() {
            WeatherRepository.refreshIfStale(CoverClockService.this);
            mHandler.postDelayed(this, WEATHER_REFRESH_MS);
        }
    };

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_REFRESH_WEATHER.equals(intent.getAction())) {
                WeatherRepository.refresh(context);
                return;
            }
            if (!CoverClockActivity.ACTION_START_WATCH.equals(intent.getAction())) {
                return;
            }
            if (!PremWatch.enabled(context)) {
                return;
            }
            acquireWakeLock();
            launch(context);
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    releaseWakeLock();
                }
            }, 300L);
        }
    };

    // Started at boot (persistent app) before the user is unlocked: the
    // credential-encrypted storage is not readable yet.  Wait for the unlock
    // instead of stopping, because nothing would start the service again and
    // the cover clock would stay dead until the next app launch.
    private final BroadcastReceiver mUnlockReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!Intent.ACTION_USER_UNLOCKED.equals(intent.getAction())) {
                return;
            }
            if (mUnlockReceiverRegistered) {
                unregisterReceiver(mUnlockReceiver);
                mUnlockReceiverRegistered = false;
            }
            setup();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        UserManager um = getSystemService(UserManager.class);
        if (um != null && !um.isUserUnlocked()) {
            registerReceiver(mUnlockReceiver, new IntentFilter(Intent.ACTION_USER_UNLOCKED));
            mUnlockReceiverRegistered = true;
            Log.i(TAG, "waiting for user unlock before touching CE storage");
            return;
        }
        setup();
    }

    private void setup() {
        if (mSetupDone) {
            return;
        }
        mSetupDone = true;
        IntentFilter filter = new IntentFilter(CoverClockActivity.ACTION_START_WATCH);
        filter.addAction(ACTION_REFRESH_WEATHER);
        registerReceiver(mReceiver, filter);
        mReceiverRegistered = true;
        WeatherRepository.refreshIfStale(this);
        mHandler.postDelayed(mWeatherRefresh, WEATHER_REFRESH_MS);
        Log.i(TAG, "watching for START_WATCH");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        mHandler.removeCallbacks(mWeatherRefresh);
        // Only unregister receivers that were really registered: an
        // unconditional unregister throws IllegalArgumentException, which used
        // to crash this service in a loop and made the framework's RescueParty
        // reboot into recovery.
        if (mUnlockReceiverRegistered) {
            unregisterReceiver(mUnlockReceiver);
            mUnlockReceiverRegistered = false;
        }
        if (mReceiverRegistered) {
            unregisterReceiver(mReceiver);
            mReceiverRegistered = false;
        }
        releaseWakeLock();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void launch(Context context) {
        Intent i = new Intent(context, CoverClockActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        try {
            context.startActivity(i);
        } catch (Throwable t) {
            Log.e(TAG, "unable to start watch", t);
        }
    }

    private void acquireWakeLock() {
        if (mWakeLock != null && mWakeLock.isHeld()) {
            mWakeLock.release();
        }
        PowerManager pm = getSystemService(PowerManager.class);
        if (pm != null) {
            mWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WatchService");
            mWakeLock.setReferenceCounted(false);
            mWakeLock.acquire(3000L);
        }
    }

    private void releaseWakeLock() {
        if (mWakeLock != null) {
            if (mWakeLock.isHeld()) {
                mWakeLock.release();
            }
            mWakeLock = null;
        }
    }
}
