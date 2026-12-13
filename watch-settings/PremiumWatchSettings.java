// SPDX-License-Identifier: Apache-2.0
package com.android.settings.display;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;

import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;

/** The display policy and the watch renderer both use these per-user settings. */
public class PremiumWatchSettings extends DashboardFragment {
    private static final String ZONE = "premium_watch_dualclock_timezoneid";
    private static final String[] CITY_NAMES = {
        "BeiJing", "LonDon", "NewYork", "Tokyo", "Paris", "Sydney", "Dubai", "Moscow"
    };

    @Override protected int getPreferenceScreenResId() { return R.xml.premium_watch; }
    @Override protected String getLogTag() { return "PremiumWatchSettings"; }
    @Override public int getMetricsCategory() { return SettingsEnums.DISPLAY; }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        ContentResolver cr = requireContext().getContentResolver();
        for (String key : new String[]{"premium_watch_switch_onoff", "sub_lcd_auto_lock",
                "premium_watch_sound", "premium_watch_display_signature"}) {
            TwoStatePreference toggle = findPreference(key);
            toggle.setChecked(Settings.System.getInt(cr, key, 1) == 1);
            toggle.setOnPreferenceChangeListener((p, v) ->
                    Settings.System.putInt(cr, key, (Boolean) v ? 1 : 0));
        }
        bindList(cr, "premium_watch_style_option", "1");
        bindList(cr, ZONE, "Europe/London");
        bindList(cr, "premium_watch_weather_city", "长春");

        EditTextPreference signature = findPreference("premiumwatch_signature_str");
        String text = Settings.System.getString(cr, signature.getKey());
        signature.setText(text == null ? "Samsung premium" : text);
        signature.setSummaryProvider(EditTextPreference.SimpleSummaryProvider.getInstance());
        signature.setOnBindEditTextListener(edit -> {
            edit.setSingleLine(true);
            edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        });
        signature.setOnPreferenceChangeListener((p, value) ->
                !value.toString().trim().isEmpty()
                && Settings.System.putString(cr, p.getKey(), value.toString()));

        Preference preview = findPreference("watch_preview");
        preview.setOnPreferenceClickListener(p -> {
            startActivity(new Intent().setClassName("org.lineageos.coverclock",
                    "org.lineageos.coverclock.CoverClockActivity").putExtra("preview", true));
            return true;
        });
    }

    private void bindList(ContentResolver cr, String key, String fallback) {
        ListPreference list = findPreference(key);
        String current = Settings.System.getString(cr, key);
        list.setValue(list.findIndexOfValue(current) < 0 ? fallback : current);
        list.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        list.setOnPreferenceChangeListener((pref, value) -> {
            int index = list.findIndexOfValue(value.toString());
            if (index < 0) return false;
            if (ZONE.equals(key) && !Settings.System.putString(cr,
                    "premium_watch_dualclock_cityname", CITY_NAMES[index])) return false;
            return Settings.System.putString(cr, key, value.toString());
        });
    }
}
