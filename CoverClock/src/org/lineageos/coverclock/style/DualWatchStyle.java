/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.DualWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;
import android.text.format.DateFormat;
import android.widget.ImageView;
import android.widget.TextView;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.widget.AnalogClock;
import org.lineageos.coverclock.widget.RotateTextView;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

public class DualWatchStyle extends WatchStyle {

    private final RotateTextView[] cityDate = new RotateTextView[17];
    private final RotateTextView[] cityDateDual = new RotateTextView[17];

    private static final int[] CITY_DATE_ID = {
            R.id.city_date_1, R.id.city_date_2, R.id.city_date_3, R.id.city_date_4,
            R.id.city_date_5, R.id.city_date_6, R.id.city_date_7, R.id.city_date_8,
            R.id.city_date_9, R.id.city_date_10, R.id.city_date_11, R.id.city_date_12,
            R.id.city_date_13, R.id.city_date_14, R.id.city_date_15, R.id.city_date_16,
            R.id.city_date_17,
    };
    private static final int[] CITY_DATE_DUAL_ID = {
            R.id.city_date_dual_1, R.id.city_date_dual_2, R.id.city_date_dual_3,
            R.id.city_date_dual_4, R.id.city_date_dual_5, R.id.city_date_dual_6,
            R.id.city_date_dual_7, R.id.city_date_dual_8, R.id.city_date_dual_9,
            R.id.city_date_dual_10, R.id.city_date_dual_11, R.id.city_date_dual_12,
            R.id.city_date_dual_13, R.id.city_date_dual_14, R.id.city_date_dual_15,
            R.id.city_date_dual_16, R.id.city_date_dual_17,
    };

    private TextView cityDay;
    private TextView cityName;
    private TextView cityNameDual;
    private RotateTextView cityDayBefore;
    private RotateTextView cityDayAfter;
    private RotateTextView cityDayDual;
    private ImageView dayNight;
    private ImageView dayNightDual;

    public DualWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock08_layout);
        mLayout = findViewById(R.id.clock08);
        signature = findViewById(R.id.clock08_name);
        dayNight = findViewById(R.id.day_night);
        dayNightDual = findViewById(R.id.day_night_dual);
        cityName = findViewById(R.id.city_name);
        cityNameDual = findViewById(R.id.city_dual_name);
        cityDayBefore = findViewById(R.id.city_day_before);
        cityDay = findViewById(R.id.city_day);
        cityDayAfter = findViewById(R.id.city_day_after);
        cityDayDual = findViewById(R.id.city_dual_day);
        mClock = findViewById(R.id.clock08_analogclock);
        mClock.setWatchStyle(0);
        for (int i = 0; i < 17; i++) {
            cityDate[i] = findViewById(CITY_DATE_ID[i]);
            cityDateDual[i] = findViewById(CITY_DATE_DUAL_ID[i]);
        }
    }

    @Override
    protected void customDisplay() {
        updateDualWatch();
    }

    private void updateDualWatch() {
        final String[] dayValue = new String[3];
        String dayValueDual;
        final Calendar c = Calendar.getInstance();
        final Calendar cDual = Calendar.getInstance();

        String timeZoneCityName = "BeiJing";
        final TimeZone currentTimeZone = c.getTimeZone();
        if (currentTimeZone.getID().contains("/")) {
            String[] parts = currentTimeZone.getID().split("/");
            timeZoneCityName = parts[parts.length - 1];
        }
        if ("Calcutta".equals(timeZoneCityName)) {
            timeZoneCityName = "Kolkata";
        }
        if ("Lord_Howe".equals(timeZoneCityName)) {
            timeZoneCityName = "Sydney";
        }
        // The stock city table shows the Chinese time zones as BeiJing.
        if ("Shanghai".equals(timeZoneCityName) || "Chongqing".equals(timeZoneCityName)
                || "Harbin".equals(timeZoneCityName) || "Urumqi".equals(timeZoneCityName)) {
            timeZoneCityName = "BeiJing";
        }
        cityName.setText(timeZoneCityName);

        cityNameDual.setText(PremWatch.dualCity(mContext));
        cDual.setTimeZone(TimeZone.getTimeZone(PremWatch.dualTimeZone(mContext)));

        final int hour = c.get(Calendar.HOUR_OF_DAY);
        final int hourDual = cDual.get(Calendar.HOUR_OF_DAY);
        final int weekDay = c.get(Calendar.DAY_OF_WEEK);
        final int weekDayDual = cDual.get(Calendar.DAY_OF_WEEK);
        final int curDateDual = cDual.get(Calendar.DAY_OF_MONTH);

        dayNight.setImageResource(hour >= 6 && hour < 18
                ? R.drawable.clock08_daynight : R.drawable.clock08_daynight_dual);
        dayNightDual.setImageResource(hourDual >= 6 && hourDual < 18
                ? R.drawable.clock08_daynight_dual : R.drawable.clock08_daynight);

        switch (weekDay) {
            case 1: dayValue[0] = "六"; dayValue[1] = "日"; dayValue[2] = "一"; break;
            case 2: dayValue[0] = "日"; dayValue[1] = "一"; dayValue[2] = "二"; break;
            case 3: dayValue[0] = "一"; dayValue[1] = "二"; dayValue[2] = "三"; break;
            case 4: dayValue[0] = "二"; dayValue[1] = "三"; dayValue[2] = "四"; break;
            case 5: dayValue[0] = "三"; dayValue[1] = "四"; dayValue[2] = "五"; break;
            case 6: dayValue[0] = "四"; dayValue[1] = "五"; dayValue[2] = "六"; break;
            default: dayValue[0] = "五"; dayValue[1] = "六"; dayValue[2] = "日"; break;
        }
        switch (weekDayDual) {
            case 1: dayValueDual = "SUN"; break;
            case 2: dayValueDual = "MON"; break;
            case 3: dayValueDual = "TUE"; break;
            case 4: dayValueDual = "WED"; break;
            case 5: dayValueDual = "THU"; break;
            case 6: dayValueDual = "FRI"; break;
            default: dayValueDual = "SAT"; break;
        }
        cityDayBefore.setText(dayValue[0]);
        cityDay.setText(dayValue[1]);
        cityDayAfter.setText(dayValue[2]);
        cityDayDual.setText(dayValueDual);
        cityDayBefore.setDegrees(349);
        cityDayAfter.setDegrees(11);
        cityDayDual.setDegrees(270);

        int degree = 180;
        for (int i = 0; i < 17; i++) {
            cityDate[i].setDegrees(degree);
            degree += (i == 0 || i == 15) ? 13 : 11;
        }
        int degree2 = 0;
        for (int i = 0; i < 17; i++) {
            cityDateDual[i].setDegrees(degree2);
            degree2 += (i == 0 || i == 15) ? 13 : 11;
        }

        c.set(Calendar.DAY_OF_MONTH, 1);
        c.roll(Calendar.DAY_OF_MONTH, -1);
        final int maxDayOfMonth = c.get(Calendar.DAY_OF_MONTH);
        c.add(Calendar.MONTH, -1);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.roll(Calendar.DAY_OF_MONTH, -1);
        final int maxDayOfPreMonth = c.get(Calendar.DAY_OF_MONTH);

        cDual.set(Calendar.DAY_OF_MONTH, 1);
        cDual.roll(Calendar.DAY_OF_MONTH, -1);
        final int maxDayOfMonthDual = cDual.get(Calendar.DAY_OF_MONTH);
        cDual.add(Calendar.MONTH, -1);
        cDual.set(Calendar.DAY_OF_MONTH, 1);
        cDual.roll(Calendar.DAY_OF_MONTH, -1);
        final int maxDayOfPreMonthDual = cDual.get(Calendar.DAY_OF_MONTH);

        final Date now = new Date(System.currentTimeMillis());
        final String dayValue2 = DateFormat.format("d", now).toString();
        cityDate[8].setText(dayValue2);

        int tmp = Integer.parseInt(dayValue2);
        for (int i = 7; i >= 0; i--) {
            tmp--;
            if (tmp < 1) {
                tmp = maxDayOfPreMonth;
            }
            cityDate[i].setText(Integer.toString(tmp));
        }
        int tmp2 = Integer.parseInt(dayValue2);
        for (int i = 9; i <= 16; i++) {
            tmp2++;
            if (tmp2 > maxDayOfMonth) {
                tmp2 = 1;
            }
            cityDate[i].setText(Integer.toString(tmp2));
        }

        cityDateDual[8].setText(Integer.toString(curDateDual));
        int tmp3 = curDateDual;
        for (int i = 7; i >= 0; i--) {
            tmp3--;
            if (tmp3 < 1) {
                tmp3 = maxDayOfPreMonthDual;
            }
            cityDateDual[i].setText(Integer.toString(tmp3));
        }
        int tmp4 = curDateDual;
        for (int i = 9; i <= 16; i++) {
            tmp4++;
            if (tmp4 > maxDayOfMonthDual) {
                tmp4 = 1;
            }
            cityDateDual[i].setText(Integer.toString(tmp4));
        }
    }
}
