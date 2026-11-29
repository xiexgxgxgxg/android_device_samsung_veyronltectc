/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.TitanBlackWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.animation.Animator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.text.format.DateFormat;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.util.WeatherRepository;
import org.lineageos.coverclock.widget.FanShapeTextView;

import java.util.Calendar;
import java.util.Date;

public class TitanBlackWatchStyle extends WatchStyle {

    private ImageView amPm;
    private ImageView analogCenter;
    private ImageView center;
    private FrameLayout digitalLayout;
    private ImageView hour;
    private ImageView hour1;
    private ImageView hour2;
    private ImageView minute;
    private ImageView minute1;
    private ImageView minute2;
    private FanShapeTextView fanShapeName;
    private TextView noWeatherData;
    private ImageView second;
    private TextView temperature;
    private TextView temperatureAfter1;
    private TextView temperatureAfter2;
    private ImageView weather;
    private ImageView weatherAfter1;
    private ImageView weatherAfter2;
    private LinearLayout weatherInfo;
    private TextView weekday;
    private TextView weekdayAfter1;
    private TextView weekdayAfter2;
    private ValueAnimator analogRotateAnimator;
    private ValueAnimator analogScaleAnimator;

    private static final int[] DIGITS = {
            R.drawable.titanblack_0, R.drawable.titanblack_1, R.drawable.titanblack_2,
            R.drawable.titanblack_3, R.drawable.titanblack_4, R.drawable.titanblack_5,
            R.drawable.titanblack_6, R.drawable.titanblack_7, R.drawable.titanblack_8,
            R.drawable.titanblack_9,
    };

    public TitanBlackWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock10_layout);
        mLayout = findViewById(R.id.clock10);
        digitalLayout = findViewById(R.id.clock10_digital_time);
        signature = findViewById(R.id.clock10_name);
        minute1 = findViewById(R.id.minite_1);
        minute2 = findViewById(R.id.minite_2);
        hour1 = findViewById(R.id.hour_1);
        hour2 = findViewById(R.id.hour_2);
        amPm = findViewById(R.id.am_pm);
        fanShapeName = findViewById(R.id.clock10_fanshape_name);
        fanShapeName.setFanShapeTextViewPath(540.0f, 972.0f, 400.0f, -90.0f, Path.Direction.CCW);
        fanShapeName.setFanShapeTypeface(mTypefaces[1]);
        weatherInfo = findViewById(R.id.weather_info);
        weekday = findViewById(R.id.weekday);
        weekdayAfter1 = findViewById(R.id.weekday_after1);
        weekdayAfter2 = findViewById(R.id.weekday_after2);
        weather = findViewById(R.id.weather);
        weatherAfter1 = findViewById(R.id.weather_after1);
        weatherAfter2 = findViewById(R.id.weather_after2);
        temperature = findViewById(R.id.temperature);
        temperatureAfter1 = findViewById(R.id.temperature_after1);
        temperatureAfter2 = findViewById(R.id.temperature_after2);
        noWeatherData = findViewById(R.id.no_weather_data);
        analogCenter = findViewById(R.id.center);
        second = findViewById(R.id.second);
        minute = findViewById(R.id.minite);
        hour = findViewById(R.id.hour);
        center = findViewById(R.id.center);
        month = findViewById(R.id.month);
        date = findViewById(R.id.date);
    }

    @Override
    protected void customDisplay() {
        displayDigitalTime();
        displayWeekday();
        displayWeatherInfo();
        displayFanShapeSignature();
        signature.setVisibility(android.view.View.INVISIBLE);
    }

    @Override
    protected void playSelfAnimation() {
        playAnim(R.anim.anim_titan_digtal, R.id.clock10_digital_time);
        playAnim(R.anim.anim_titan_black_circle, R.id.black_circle);
        playAnimWithOffset(R.anim.anim_titan_white_circle_1, R.id.white_circle_01, 167L);
        playAnimWithOffset(R.anim.anim_titan_white_circle_2, R.id.white_circle_02, 267L);
        playAnimWithOffset(R.anim.anim_titan_white_circle_2, R.id.white_circle_03, 367L);
        playAnimWithOffset(R.anim.anim_titan_month_date, R.id.monthDate, 1400L);
        playAnimWithOffset(R.anim.anim_titan_month_date, R.id.clock10_fanshape_name, 1400L);
        playAnalogClockAnimator();
    }

    private void displayDigitalTime() {
        mCalendar.setTimeInMillis(System.currentTimeMillis());
        int hourValue = mCalendar.get(Calendar.HOUR);
        int hourOfDay = mCalendar.get(Calendar.HOUR_OF_DAY);
        int minuteValue = mCalendar.get(Calendar.MINUTE);
        int ampm = mCalendar.get(Calendar.AM_PM);
        if (ampm == Calendar.AM) {
            amPm.setImageResource(R.drawable.titanblack_am);
        } else {
            amPm.setImageResource(R.drawable.titanblack_pm);
            if (hourOfDay == 0) {
                hourOfDay = 12;
            }
            hourValue = hourOfDay % 12;
            if (hourValue == 0) {
                hourValue = 12;
            }
        }
        hour1.setImageResource(DIGITS[hourValue / 10]);
        hour2.setImageResource(DIGITS[hourValue % 10]);
        minute1.setImageResource(DIGITS[minuteValue / 10]);
        minute2.setImageResource(DIGITS[minuteValue % 10]);
    }

    private void displayWeekday() {
        Date now = new Date(System.currentTimeMillis());
        weekday.setText(DateFormat.format("EEE", now).toString().toUpperCase());
        weekdayAfter1.setText(DateFormat.format("EEE",
                new Date(System.currentTimeMillis() + 86400000L)).toString().toUpperCase());
        weekdayAfter2.setText(DateFormat.format("EEE",
                new Date(System.currentTimeMillis() + 172800000L)).toString().toUpperCase());
    }

    private void displayWeatherInfo() {
        // AccuWeather is gone; WeatherRepository fills the same preference
        // keys from Open-Meteo, so the layout code stays the stock one.
        WeatherRepository.refreshIfStale(mContext);
        if (!WeatherRepository.isUsable(mContext)) {
            weatherInfo.setVisibility(android.view.View.GONE);
            noWeatherData.setVisibility(android.view.View.VISIBLE);
            return;
        }
        final SharedPreferences pref = mContext.getSharedPreferences(
                "com.sec.android.app.premiumwatch.weather_preferences", Context.MODE_PRIVATE);
        weather.setImageResource(WeatherRepository.iconRes(
                pref.getInt(WeatherRepository.KEY_ICON, WeatherRepository.ICON_PARTLY_SUNNY)));
        weatherAfter1.setImageResource(WeatherRepository.iconRes(
                pref.getInt(WeatherRepository.KEY_TOMORROW_ICON, WeatherRepository.ICON_PARTLY_SUNNY)));
        weatherAfter2.setImageResource(WeatherRepository.iconRes(
                pref.getInt(WeatherRepository.KEY_AFTER_ICON, WeatherRepository.ICON_PARTLY_SUNNY)));
        temperature.setText(String.format(java.util.Locale.US, "%d",
                (int) pref.getFloat(WeatherRepository.KEY_TEMP, 0f)) + "\u00b0c");
        temperatureAfter1.setText(String.format(java.util.Locale.US, "%d/%d",
                (int) pref.getFloat(WeatherRepository.KEY_TOMORROW_MIN, 0f),
                (int) pref.getFloat(WeatherRepository.KEY_TOMORROW_MAX, 0f)) + "\u00b0c");
        temperatureAfter2.setText(String.format(java.util.Locale.US, "%d/%d",
                (int) pref.getFloat(WeatherRepository.KEY_AFTER_MIN, 0f),
                (int) pref.getFloat(WeatherRepository.KEY_AFTER_MAX, 0f)) + "\u00b0c");
        weatherInfo.setVisibility(android.view.View.VISIBLE);
        noWeatherData.setVisibility(android.view.View.GONE);
    }

    public void displayFanShapeSignature() {
        if (fanShapeName == null) {
            return;
        }
        if (!PremWatch.signatureEnabled(mContext)) {
            fanShapeName.setVisibility(android.view.View.INVISIBLE);
            return;
        }
        String str = PremWatch.signature(mContext);
        fanShapeName.setText(str);
        fanShapeName.setFanShapeTypeface(containsChinese(str) ? mTypefaces[1] : mTypefaces[0]);
    }

    private void setAnalogClockPosition(boolean initial) {
        mCalendar.setTimeInMillis(System.currentTimeMillis());
        final int sec = mCalendar.get(Calendar.SECOND);
        final int min = mCalendar.get(Calendar.MINUTE);
        final int hourValue = mCalendar.get(Calendar.HOUR);
        final int milli = mCalendar.get(Calendar.MILLISECOND) - 500;

        float secDegree;
        if (initial) {
            secDegree = ((sec + ((milli + 733 + 1233) / 1000.0f)) / 60.0f) * 360.0f;
        } else {
            secDegree = ((sec + (milli / 1000.0f)) / 60.0f) * 360.0f;
        }
        second.setPivotX(2.0f);
        second.setPivotY(408.0f);
        second.setRotation(secDegree);

        float minDegree = ((min + (sec / 60.0f)) / 60.0f) * 360.0f;
        float minLeftTopX = ((278.0f * (float) Math.sin(Math.toRadians(minDegree))) + 540.0f) - 8.0f;
        float minLeftTopY = (972.0f - (278.0f * (float) Math.cos(Math.toRadians(minDegree)))) - 163.0f;
        ViewGroup.MarginLayoutParams params =
                (ViewGroup.MarginLayoutParams) minute.getLayoutParams();
        params.setMargins((int) minLeftTopX, (int) minLeftTopY, 0, 0);
        minute.requestLayout();
        minute.setPivotX(8.0f);
        minute.setPivotY(163.0f);
        minute.setRotation(minDegree);

        float hourDegree = ((hourValue + (min / 60.0f)) / 12.0f) * 360.0f;
        hour.setPivotX(8.0f);
        hour.setPivotY(250.0f);
        hour.setRotation(hourDegree);
    }

    private void playAnalogClockAnimator() {
        setAnalogClockPosition(true);
        analogRotateAnimator = ValueAnimator.ofFloat(0f, 360f);
        analogRotateAnimator.setDuration(60000L);
        analogRotateAnimator.setRepeatCount(ValueAnimator.INFINITE);
        analogRotateAnimator.setInterpolator(new LinearInterpolator());
        analogRotateAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                setAnalogClockPosition(false);
            }
        });

        analogScaleAnimator = ValueAnimator.ofFloat(0f, 1f);
        analogScaleAnimator.setDuration(733L);
        analogScaleAnimator.setStartDelay(1233L);
        analogScaleAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        analogScaleAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float val = (Float) animation.getAnimatedValue();
                second.setScaleX(val);
                second.setScaleY(val);
                minute.setScaleX(val);
                minute.setScaleY(val);
                hour.setScaleX(val);
                hour.setScaleY(val);
            }
        });
        analogScaleAnimator.addListener(new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(Animator animation) {
                second.setVisibility(android.view.View.VISIBLE);
                minute.setVisibility(android.view.View.VISIBLE);
                hour.setVisibility(android.view.View.VISIBLE);
                center.setVisibility(android.view.View.VISIBLE);
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                analogRotateAnimator.start();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
            }

            @Override
            public void onAnimationRepeat(Animator animation) {
            }
        });
        analogScaleAnimator.start();
    }
}
