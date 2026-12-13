/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.activity.PremiumWatch).
 */

package org.lineageos.coverclock;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.View;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManager;

import org.lineageos.coverclock.style.WatchStyle;
import org.lineageos.coverclock.style.WatchStyleManager;
import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.util.SoundPlayer;

/**
 * The "premium watch" shown on the outer panel when the folder is closed.
 *
 * Behaviour is the stock one: five seconds after onResume the face fades out
 * (2 s alpha animation), 500 ms later PAUSE_WATCH is broadcast and the activity
 * finishes; PhoneWindowManager then puts the device to sleep.  Opening the lid
 * broadcasts com.samsung.flipfolder.OPEN and the activity finishes immediately.
 */
public class CoverClockActivity extends Activity {

    public static final String TAG = "PremiumWatch";
    public static final String ACTION_START_WATCH = "com.sec.android.intent.action.START_WATCH";
    public static final String ACTION_PAUSE_WATCH = "com.sec.android.intent.action.PAUSE_WATCH";
    public static final String ACTION_STOP_WATCH = "com.sec.android.intent.action.STOP_WATCH";
    public static final String ACTION_FLIP_OPEN = "com.samsung.flipfolder.OPEN";

    private CountDownTimer mAutoDestroyTimer;
    private GestureDetector mGestureDetector;
    private CountDownTimer mTimer;
    private WatchStyle mWatchStyle;

    private boolean firstDisplay = true;
    private boolean isOnpause = false;
    private boolean isLongPress = false;
    private boolean flipOpen = false;
    private boolean mKeepScreenOn = false;
    private boolean mPreview = false;
    private long mCreateTime;
    private boolean mIsBroadcastReceiverRegistered = false;
    private int mBatteryStatus = 3;
    private int mBatteryHealth = 2;
    private int mPlugType = 0;

    private BroadcastReceiver folderOpenReceiver;
    private AudioManager mAudioManager;
    private final Handler mHandler = new Handler();

    private final BroadcastReceiver mBatteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                mBatteryStatus = intent.getIntExtra("status", 3);
                mBatteryHealth = intent.getIntExtra("health", 2);
                mPlugType = intent.getIntExtra("plugged", 0);
            }
            if (mKeepScreenOn && mBatteryStatus != 4 && mBatteryHealth == 2) {
                mKeepScreenOn = false;
                WakeLock.acquire(getApplicationContext());
                setTimer();
            }
        }
    };

    private final GestureDetector.SimpleOnGestureListener mGestureListener =
            new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                    if (e1 == null || e2 == null) {
                        return false;
                    }
                    final float deltaX = e2.getX() - e1.getX();
                    final float deltaY = e2.getY() - e1.getY();
                    if (Math.abs(deltaY) > Math.abs(deltaX)
                            && deltaY < -120.0f
                            && e1.getY() > getResources().getDisplayMetrics().heightPixels * 0.55f) {
                        exitWatch(false);
                        return true;
                    }
                    if (Math.abs(deltaX) > 200.0f) {
                        exitWatch(false);
                        return true;
                    }
                    return false;
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // The cover display has no room for a navigation bar.  When the user
        // enables the on-screen nav bar its insets squeezed the clock layout,
        // so keep the watch edge-to-edge with the system bars hidden.
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        Log.i(TAG, "onCreate");
        mCreateTime = SystemClock.uptimeMillis();
        firstDisplay = true;
        mPreview = getIntent().getBooleanExtra("preview", false);

        setShowWhenLocked(true);
        setTurnScreenOn(true);

        folderOpenReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (ACTION_FLIP_OPEN.equals(intent.getAction())) {
                    // A sticky broadcast from a previous "lid opened" is still
                    // queued in the system when the activity starts after a
                    // close; it must not dismiss the fresh watch.
                    if (SystemClock.uptimeMillis() - mCreateTime < 1200L
                            && intent.getBooleanExtra("flipOpen", false)) {
                        return;
                    }
                    flipOpen = intent.getBooleanExtra("flipOpen", false);
                    if (flipOpen) {
                        releaseClock();
                        finish();
                    }
                }
            }
        };
        registerReceiver(folderOpenReceiver, new IntentFilter(ACTION_FLIP_OPEN));

        mWatchStyle = WatchStyleManager.getInstance(this).getWatchStyle(this, PremWatch.style(this));
        setWindowParameters();
        mGestureDetector = new GestureDetector(this, mGestureListener);
    }

    private void setWindowParameters() {
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void playInterSound() {
        if (!PremWatch.sound(this)) {
            return;
        }
        SoundPlayer player = new SoundPlayer();
        player.setSoundFile(R.raw.clock_wakeup);
        player.prepare(this);
        player.play();
    }

    private void setView() {
        stopClockSound();
        if (mWatchStyle != null) {
            mWatchStyle.initWatchView();
            mWatchStyle.updateWatchView();
            mWatchStyle.playAnimation();
        }
    }

    private void setTimer() {
        if (mTimer != null) {
            mTimer.cancel();
            mTimer = null;
        }
        mTimer = new CountDownTimer(5000L, 1000L) {
            @Override
            public void onFinish() {
                firstDisplay = false;
                if (mWatchStyle != null) {
                    mWatchStyle.playExitAnimation();
                }
                mHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!isOnpause) {
                            exitWatch(true);
                        } else {
                            finish();
                        }
                    }
                }, 500L);
            }

            @Override
            public void onTick(long millisUntilFinished) {
            }
        }.start();
    }

    private void exitWatch(boolean lockAfterAnimation) {
        if (mPreview) {
            finish();
            return;
        }
        if (lockAfterAnimation) {
            sendBroadcast(new Intent(ACTION_PAUSE_WATCH));
        }
        finish();
    }

    private void setAutoDestroyTimer() {
        if (mAutoDestroyTimer != null) {
            mAutoDestroyTimer.cancel();
            mAutoDestroyTimer = null;
        }
        mAutoDestroyTimer = new CountDownTimer(1000L, 1000L) {
            @Override
            public void onFinish() {
                mHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        finish();
                    }
                }, 10L);
            }

            @Override
            public void onTick(long millisUntilFinished) {
            }
        }.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mPreview) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                finish();
            }
            return true;
        }
        if (mGestureDetector == null) {
            mGestureDetector = new GestureDetector(this, mGestureListener);
        }
        mGestureDetector.onTouchEvent(event);
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.i(TAG, "onResume firstDisplay=" + firstDisplay);
        isOnpause = false;
        if (mWatchStyle != null) {
            mWatchStyle.setClockTick(true);
        }
        WakeLock.acquire(getApplicationContext());

        StatusBarManager statusBar = getSystemService(StatusBarManager.class);
        if (statusBar != null) {
            try {
                statusBar.disable(StatusBarManager.DISABLE_EXPAND);
            } catch (SecurityException ignored) {
            }
        }

        if (mAutoDestroyTimer != null) {
            mAutoDestroyTimer.cancel();
            mAutoDestroyTimer = null;
        }
        if (!mPreview) {
            setTimer();
        }

        if (firstDisplay) {
            firstDisplay = false;
            playInterSound();
            setView();
            Intent battery = getApplicationContext().registerReceiver(mBatteryReceiver,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            mIsBroadcastReceiverRegistered = true;
            if (battery != null) {
                mBatteryStatus = battery.getIntExtra("status", 3);
                mBatteryHealth = battery.getIntExtra("health", 2);
                mPlugType = battery.getIntExtra("plugged", 0);
                mKeepScreenOn = mBatteryStatus == 4 && mBatteryHealth != 2
                        && (mPlugType == 1 || mPlugType == 2 || mPlugType == 4);
            }
            if (mKeepScreenOn) {
                WakeLock.release();
            }
        }
    }

    @Override
    protected void onPause() {
        Log.i(TAG, "onPause flipOpen=" + flipOpen);
        isOnpause = true;
        super.onPause();
        if (mWatchStyle != null) {
            mWatchStyle.setClockTick(false);
        }
        if (mIsBroadcastReceiverRegistered) {
            try {
                getApplicationContext().unregisterReceiver(mBatteryReceiver);
            } catch (IllegalArgumentException ignored) {
                // already gone (e.g. a failed process restart)
            }
            mIsBroadcastReceiverRegistered = false;
        }
        StatusBarManager statusBar = getSystemService(StatusBarManager.class);
        if (statusBar != null) {
            try {
                statusBar.disable(0);
            } catch (SecurityException ignored) {
            }
        }
        if (!flipOpen) {
            setAutoDestroyTimer();
        }
        if (mTimer != null) {
            mTimer.cancel();
            mTimer = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.i(TAG, "onDestroy");
        WakeLock.release();
        mKeepScreenOn = false;
        StatusBarManager statusBar = getSystemService(StatusBarManager.class);
        if (statusBar != null) {
            try {
                statusBar.disable(0);
            } catch (SecurityException ignored) {
            }
        }
        if (folderOpenReceiver != null) {
            unregisterReceiver(folderOpenReceiver);
        }
        sendBroadcast(new Intent(ACTION_STOP_WATCH));
        if (mTimer != null) {
            mTimer.cancel();
            mTimer = null;
        }
        if (mAutoDestroyTimer != null) {
            mAutoDestroyTimer.cancel();
            mAutoDestroyTimer = null;
        }
        releaseClock();
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        final boolean up = event.getAction() == KeyEvent.ACTION_UP;
        final boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (down && event.isLongPress()) {
            isLongPress = true;
        }
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_ENTER:
                if (!up) {
                    return true;
                }
                finish();
                return true;
            case KeyEvent.KEYCODE_BACK:
                if (mPreview) {
                    finish();
                }
                return true;
            case KeyEvent.KEYCODE_POWER:
                if (!up) {
                    return true;
                }
                if (!isLongPress) {
                    mHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            exitWatch(true);
                        }
                    }, 200L);
                    return true;
                }
                isLongPress = false;
                return true;
            case KeyEvent.KEYCODE_MENU:
            case 1043:
            case 1044:
                return true;
            default:
                return super.dispatchKeyEvent(event);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) {
            if (mAudioManager == null) {
                mAudioManager = getSystemService(AudioManager.class);
            }
            if (mAudioManager != null) {
                mAudioManager.adjustSuggestedStreamVolume(
                        keyCode == KeyEvent.KEYCODE_VOLUME_UP
                                ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                        AudioManager.USE_DEFAULT_STREAM_TYPE, 0);
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        if (mPreview) {
            finish();
        }
        // otherwise swallowed, like the stock watch
    }

    private void stopClockSound() {
        if (mWatchStyle != null) {
            mWatchStyle.stopClockSound();
        }
    }

    private void releaseClock() {
        if (mWatchStyle != null) {
            mWatchStyle.releaseClock();
        }
    }

    private static class WakeLock {
        private static PowerManager.WakeLock sWakeLock;

        static void acquire(Context context) {
            if (sWakeLock != null && sWakeLock.isHeld()) {
                sWakeLock.release();
            }
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isScreenOn()) {
                sWakeLock = pm.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE,
                        "PremiumWatch");
                sWakeLock.acquire();
            }
        }

        static void release() {
            if (sWakeLock != null) {
                if (sWakeLock.isHeld()) {
                    sWakeLock.release();
                }
                sWakeLock = null;
            }
        }
    }
}
