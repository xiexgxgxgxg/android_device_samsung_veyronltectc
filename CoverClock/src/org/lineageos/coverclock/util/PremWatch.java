/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.util;

import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;

/**
 * The stock Settings.System keys, with the stock defaults written back when a
 * key has never been set.  Keeping the exact key names means a data partition
 * migrated from the stock ROM keeps its PremiumWatch preferences.
 */
public final class PremWatch {

    public static final String KEY_SWITCH = "premium_watch_switch_onoff";
    public static final String KEY_STYLE = "premium_watch_style_option";
    public static final String KEY_AUTO_LOCK = "sub_lcd_auto_lock";
    public static final String KEY_SOUND = "premium_watch_sound";
    public static final String KEY_SIGNATURE_ON = "premium_watch_display_signature";
    public static final String KEY_SIGNATURE = "premiumwatch_signature_str";
    public static final String KEY_DUAL_CITY = "premium_watch_dualclock_cityname";
    public static final String KEY_DUAL_TZ = "premium_watch_dualclock_timezoneid";

    public static final String DEFAULT_SIGNATURE = "Samsung premium";
    public static final String DEFAULT_CITY = "LonDon";
    public static final String DEFAULT_TZ = "Europe/London";

    private PremWatch() {
    }

    public static int style(Context c) {
        return getInt(c, KEY_STYLE, 1);
    }

    public static boolean enabled(Context c) {
        return getInt(c, KEY_SWITCH, 1) == 1;
    }

    public static boolean autoLock(Context c) {
        return getInt(c, KEY_AUTO_LOCK, 1) == 1;
    }

    public static boolean sound(Context c) {
        return getInt(c, KEY_SOUND, 1) == 1;
    }

    public static boolean signatureEnabled(Context c) {
        return getInt(c, KEY_SIGNATURE_ON, 1) == 1;
    }

    public static String signature(Context c) {
        String s = getString(c, KEY_SIGNATURE);
        return s != null ? s : DEFAULT_SIGNATURE;
    }

    public static String dualCity(Context c) {
        String s = getString(c, KEY_DUAL_CITY);
        return s != null ? s : DEFAULT_CITY;
    }

    public static String dualTimeZone(Context c) {
        String s = getString(c, KEY_DUAL_TZ);
        return s != null ? s : DEFAULT_TZ;
    }

    public static int getInt(Context c, String key, int def) {
        ContentResolver cr = c.getContentResolver();
        int v = Settings.System.getInt(cr, key, def);
        if (Settings.System.getString(cr, key) == null) {
            Settings.System.putInt(cr, key, def);
        }
        return v;
    }

    public static String getString(Context c, String key) {
        try {
            return Settings.System.getString(c.getContentResolver(), key);
        } catch (Throwable t) {
            return null;
        }
    }
}
