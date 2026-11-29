/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.WatchStyle).
 */

package org.lineageos.coverclock.style;

import android.app.Activity;
import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.widget.AnalogClock;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class WatchStyle {

    protected final Context mContext;
    protected final Activity mActivity;
    protected final Calendar mCalendar = Calendar.getInstance();
    protected FrameLayout mLayout;
    protected AnalogClock mClock;
    protected Typeface[] mTypefaces;
    protected TextView signature;
    protected TextView date;
    protected TextView day;
    protected TextView month;

    public WatchStyle(Context context) {
        mContext = context;
        mActivity = context instanceof Activity ? (Activity) context : null;
        loadTypeFaces();
    }

    public void initWatchView() {
    }

    protected void loadTypeFaces() {
        mTypefaces = new Typeface[2];
        try {
            AssetManager am = mContext.getAssets();
            mTypefaces[0] = Typeface.createFromAsset(am, "fonts/Georgia-BoldItalic.ttf");
        } catch (Throwable t) {
            mTypefaces[0] = Typeface.SERIF;
        }
        try {
            Context fontPkg = mContext.createPackageContext("com.monotype.android.font.kaiti", 0);
            mTypefaces[1] = Typeface.createFromAsset(fontPkg.getAssets(), "fonts/Kaiti.ttf");
        } catch (Throwable t) {
            mTypefaces[1] = Typeface.DEFAULT_BOLD;
        }
    }

    public void updateWatchView() {
        displaySignature();
        displayDayDate();
        customDisplay();
    }

    public void playEnterAnimation() {
        Animation animation = AnimationUtils.loadAnimation(mContext, R.anim.anim_start);
        animation.setFillAfter(true);
        mLayout.startAnimation(animation);
    }

    public void playExitAnimation() {
        Animation animation = AnimationUtils.loadAnimation(mContext, R.anim.anim_exit);
        animation.setFillAfter(true);
        mLayout.startAnimation(animation);
    }

    protected void playSelfAnimation() {
    }

    public void playAnimation() {
        playEnterAnimation();
        playSelfAnimation();
    }

    public void playViewAnim(int resId, int viewId) {
        Animation anim = AnimationUtils.loadAnimation(mContext, resId);
        ImageView view = findViewById(viewId);
        if (anim != null && view != null) {
            anim.setInterpolator(new LinearInterpolator());
            view.startAnimation(anim);
        }
    }

    public void playAnim(int resId, int viewId) {
        Animation anim = AnimationUtils.loadAnimation(mContext, resId);
        View view = findViewById(viewId);
        if (anim != null && view != null) {
            anim.setFillAfter(true);
            view.startAnimation(anim);
            view.setVisibility(View.VISIBLE);
        }
    }

    public void playAnimWithOffset(int resId, int viewId, long startOffset) {
        Animation anim = AnimationUtils.loadAnimation(mContext, resId);
        View view = findViewById(viewId);
        if (anim != null && view != null) {
            anim.setFillAfter(true);
            anim.setStartOffset(startOffset);
            view.startAnimation(anim);
            view.setVisibility(View.VISIBLE);
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends View> T findViewById(int id) {
        return mActivity != null ? (T) mActivity.findViewById(id) : null;
    }

    public void displaySignature() {
        if (signature == null) {
            return;
        }
        if (!PremWatch.signatureEnabled(mContext)) {
            signature.setVisibility(View.INVISIBLE);
            return;
        }
        String str = PremWatch.signature(mContext);
        if (mTypefaces == null) {
            loadTypeFaces();
        }
        signature.setText(str);
        signature.setTypeface(containsChinese(str) ? mTypefaces[1] : mTypefaces[0]);
    }

    protected static boolean containsChinese(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) > 0x7F) {
                return true;
            }
        }
        return false;
    }

    public void displayDayDate() {
        Date now = new Date(System.currentTimeMillis());
        // Samsung's zh calendar formatting returns the full weekday name
        // ("星期日"), AOSP's short form is "周日"; the stock screenshots show
        // the full name, so use EEEE for Chinese.
        final boolean chinese = "zh".equals(Locale.getDefault().getLanguage());
        String dayValue = DateFormat.format(chinese ? "EEEE" : "EEE", now).toString();
        if (!chinese) {
            dayValue = dayValue.toUpperCase(Locale.ENGLISH);
        }
        String dateValue = DateFormat.format("d", now).toString();
        String monthValue = new SimpleDateFormat("MMM", Locale.ENGLISH).format(now);
        if (day != null) {
            day.setText(dayValue);
        }
        if (date != null) {
            date.setText(dateValue);
        }
        if (month != null) {
            month.setText(monthValue);
        }
    }

    protected void customDisplay() {
    }

    public void setClockTick(boolean tick) {
        if (mClock != null) {
            mClock.setTick(tick);
        }
    }

    public void stopClockSound() {
        if (mClock != null) {
            mClock.stopSound();
        }
    }

    public void releaseClock() {
        if (mClock != null) {
            mClock.stopSound();
            mClock = null;
        }
    }
}
