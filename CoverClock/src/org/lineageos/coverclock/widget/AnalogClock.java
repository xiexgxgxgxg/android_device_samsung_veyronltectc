/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.widget.AnalogClock).
 */

package org.lineageos.coverclock.widget;

import android.content.Context;
import android.media.AudioManager;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.SoundPlayer;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * The stock watch widget.  The hands are drawables from the original QMG
 * assets; positions and rotation centres are the stock ones.
 */
public class AnalogClock extends View {

    private final Calendar mLocal = Calendar.getInstance();
    private final Calendar mDual = Calendar.getInstance();

    protected Drawable mCenter;
    protected Drawable mCenterDual;
    protected Drawable mHourHand;
    protected Drawable mHourHandDual;
    protected Drawable mMinuteHand;
    protected Drawable mMinuteHandDual;
    protected Drawable mSecHand;
    protected Drawable mSecHandDual;

    protected boolean mChanged;
    protected boolean showDate;
    private boolean mTick = true;
    private boolean mAttached;
    private int mWatchStyle = -1;
    private float mHour;
    private float mMinutes;
    private float mSecond;
    private float mHourDual;
    private float mMinutesDual;
    private float mSecondDual;

    private final String mDualClockTz;
    private SoundPlayer mTickPlayer;
    private SoundPlayer mTacPlayer;
    private final boolean mPlaySound;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTickRunnable = new Runnable() {
        @Override
        public void run() {
            onTimeChanged();
            if (mAttached) {
                mHandler.postDelayed(this, 1000L);
            }
        }
    };

    public AnalogClock(Context context) {
        this(context, null);
    }

    public AnalogClock(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AnalogClock(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.AnalogClock);
        mHourHand = a.getDrawable(R.styleable.AnalogClock_hand_hour);
        mHourHandDual = a.getDrawable(R.styleable.AnalogClock_hand_hour_dual);
        mMinuteHand = a.getDrawable(R.styleable.AnalogClock_hand_minute);
        mMinuteHandDual = a.getDrawable(R.styleable.AnalogClock_hand_minute_dual);
        mSecHand = a.getDrawable(R.styleable.AnalogClock_hand_sec);
        mSecHandDual = a.getDrawable(R.styleable.AnalogClock_hand_sec_dual);
        mCenter = a.getDrawable(R.styleable.AnalogClock_center);
        mCenterDual = a.getDrawable(R.styleable.AnalogClock_center_dual);
        showDate = a.getBoolean(R.styleable.AnalogClock_showDate, false);
        a.recycle();

        // The tick is on out of the box; it still follows the system sound
        // policy (silent/vibrate or a muted system stream stay quiet).
        mPlaySound = Settings.System.getInt(context.getContentResolver(),
                "premium_watch_sound", 1) == 1;
        String tz = Settings.System.getString(context.getContentResolver(),
                "premium_watch_dualclock_timezoneid");
        mDualClockTz = tz != null ? tz : "Europe/London";
        mDual.setTimeZone(TimeZone.getTimeZone(mDualClockTz));
    }

    private void prepareSounds() {
        if (!mPlaySound || mTickPlayer != null) {
            return;
        }
        mTickPlayer = new SoundPlayer();
        mTickPlayer.setSoundFile(R.raw.clock_tick);
        mTickPlayer.prepare(getContext());
        mTacPlayer = new SoundPlayer();
        mTacPlayer.setSoundFile(R.raw.clock_tac);
        mTacPlayer.prepare(getContext());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mAttached = true;
        mDual.setTimeZone(TimeZone.getTimeZone(mDualClockTz));
        prepareSounds();
        onTimeChanged();
        mHandler.removeCallbacks(mTickRunnable);
        mHandler.postDelayed(mTickRunnable, 1000L);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mAttached = false;
        mHandler.removeCallbacks(mTickRunnable);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mChanged = true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final boolean changed = mChanged;
        if (changed) {
            mChanged = false;
        }
        final int availableWidth = getRight() - getLeft();
        final int availableHeight = getBottom() - getTop();
        int x = availableWidth / 2;
        int y = availableHeight / 2;
        int y1 = y;
        int y2 = y;
        if (mWatchStyle == 2) {
            y = (int) getResources().getDimension(R.dimen.analog_clock_watch_style2_y);
        } else if (mWatchStyle == 0) {
            x = 540;
            y1 = 495;
            y2 = 1422;
        } else if (mWatchStyle == 5) {
            y = 887;
        }

        if (mWatchStyle == 0) {
            drawHand(canvas, mHourHand, x, y1, (mHour / 12.0f) * 360.0f, changed);
            drawHand(canvas, mMinuteHand, x, y1, (mMinutes / 60.0f) * 360.0f, changed);
            drawHand(canvas, mSecHand, x, y1, (mSecond / 60.0f) * 360.0f, changed);
            drawCenter(canvas, mCenter, x, y1, changed);
            drawHand(canvas, mHourHandDual, x, y2, (mHourDual / 12.0f) * 360.0f, changed);
            drawHand(canvas, mMinuteHandDual, x, y2, (mMinutesDual / 60.0f) * 360.0f, changed);
            drawHand(canvas, mSecHandDual, x, y2, (mSecondDual / 60.0f) * 360.0f, changed);
            drawCenter(canvas, mCenterDual, x, y2, changed);
        } else {
            drawHand(canvas, mHourHand, x, y, (mHour / 12.0f) * 360.0f, changed);
            drawHand(canvas, mMinuteHand, x, y, (mMinutes / 60.0f) * 360.0f, changed);
            if (mSecHand != null) {
                drawHand(canvas, mSecHand, x, y, (mSecond / 60.0f) * 360.0f, changed);
            }
            if (mCenter != null) {
                drawCenter(canvas, mCenter, x, y, changed);
            }
        }
        onTimeChanged();
    }

    private void drawHand(Canvas canvas, Drawable hand, int x, int y, float degrees,
                          boolean changed) {
        if (hand == null) {
            return;
        }
        canvas.save();
        canvas.rotate(degrees, x, y);
        if (changed) {
            final int w = hand.getIntrinsicWidth();
            final int h = hand.getIntrinsicHeight();
            hand.setBounds(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        }
        hand.draw(canvas);
        canvas.restore();
    }

    private void drawCenter(Canvas canvas, Drawable center, int x, int y, boolean changed) {
        if (center == null) {
            return;
        }
        if (changed) {
            final int w = center.getIntrinsicWidth();
            final int h = center.getIntrinsicHeight();
            center.setBounds(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        }
        center.draw(canvas);
    }

    protected void onTimeChanged() {
        mLocal.setTimeInMillis(System.currentTimeMillis());
        mDual.setTimeZone(TimeZone.getTimeZone(mDualClockTz));
        mDual.setTimeInMillis(System.currentTimeMillis());

        final int hour = mLocal.get(Calendar.HOUR_OF_DAY);
        final int minute = mLocal.get(Calendar.MINUTE);
        final int second = mLocal.get(Calendar.SECOND);
        final int hourDual = mDual.get(Calendar.HOUR_OF_DAY);
        final int minuteDual = mDual.get(Calendar.MINUTE);
        final int secondDual = mDual.get(Calendar.SECOND);

        mMinutes = minute + second / 60.0f;
        mHour = hour + mMinutes / 60.0f;
        mMinutesDual = minuteDual + secondDual / 60.0f;
        mHourDual = hourDual + mMinutesDual / 60.0f;

        mChanged = true;
        if (mSecond != second) {
            invalidate();
            if (mPlaySound && mTick && isSoundAllowed()) {
                SoundPlayer p = (second % 2 == 0) ? mTickPlayer : mTacPlayer;
                if (p != null) {
                    p.play();
                }
            }
        }
        mSecond = second;
        mSecondDual = secondDual;
    }

    public void setWatchStyle(int watchStyle) {
        this.mWatchStyle = watchStyle;
        invalidate();
    }

    private boolean isSoundAllowed() {
        // Re-read the switch every tick so toggling it in Settings takes effect
        // while the watch is showing, not only after the view is recreated.
        if (Settings.System.getInt(getContext().getContentResolver(),
                "premium_watch_sound", 1) != 1) {
            return false;
        }
        AudioManager am = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
        if (am == null) {
            return true;
        }
        if (am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
            return false;
        }
        return !am.isStreamMute(AudioManager.STREAM_SYSTEM);
    }

    public void setTick(boolean tick) {
        mTick = tick;
    }

    public void stopSound() {
        if (mTickPlayer != null) {
            mTickPlayer.stop();
            mTickPlayer = null;
        }
        if (mTacPlayer != null) {
            mTacPlayer.stop();
            mTacPlayer = null;
        }
        mHandler.removeCallbacks(mTickRunnable);
    }
}
