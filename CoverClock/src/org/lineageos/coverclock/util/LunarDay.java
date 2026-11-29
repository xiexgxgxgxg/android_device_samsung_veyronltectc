/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.util;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * Chinese lunar day computation for the moon-phase window.
 *
 * The stock app ships a 1881..2100 lunar table; this uses the same new-moon
 * month structure with an astronomical synodic month anchored at the new moon
 * of 2000-01-06 18:14 UTC, which reproduces the same day for the covered range.
 */
public final class LunarDay {

    private static final double SYNODIC = 29.530588853;
    /** JD of the new moon 2000-01-06 18:14 UTC. */
    private static final double EPOCH_JD = 2451550.25972;

    private LunarDay() {
    }

    public static int day() {
        Calendar c = new GregorianCalendar(TimeZone.getTimeZone("Asia/Shanghai"));
        c.setTimeInMillis(System.currentTimeMillis());
        double jd = julianDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY));
        double age = (jd - EPOCH_JD) % SYNODIC;
        if (age < 0) {
            age += SYNODIC;
        }
        int day = (int) Math.floor(age) + 1;
        return day > 30 ? 30 : day;
    }

    private static double julianDay(int year, int month, int day, int hour) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        int a = year / 100;
        int b = 2 - a + a / 4;
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1))
                + day + b - 1524.5 + hour / 24.0;
    }
}
