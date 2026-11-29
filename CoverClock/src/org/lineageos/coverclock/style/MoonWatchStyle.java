/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.MoonWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;
import android.widget.ImageView;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.LunarDay;

public class MoonWatchStyle extends WatchStyle {

    private static final int[] DURATION = {1, 5, 9, 13, 16, 21, 24, 28};
    private static final int[] DARK_FRAMES = {
            R.drawable.moon_step_00, R.drawable.moon_step_01, R.drawable.moon_step_02,
            R.drawable.moon_step_03, R.drawable.moon_step_04, R.drawable.moon_step_05,
            R.drawable.moon_step_06, R.drawable.moon_step_07,
    };
    private static final int[] LIGHT_FRAMES = {
            R.drawable.light_moon_step_00, R.drawable.light_moon_step_01,
            R.drawable.light_moon_step_02, R.drawable.light_moon_step_03,
            R.drawable.light_moon_step_04, R.drawable.light_moon_step_05,
            R.drawable.light_moon_step_06, R.drawable.light_moon_step_07,
    };

    protected ImageView moonPhase;

    public MoonWatchStyle(Context context) {
        super(context);
    }

    @Override
    protected void customDisplay() {
        displayMoonPhase();
    }

    private void displayMoonPhase() {
        if (moonPhase == null) {
            return;
        }
        final int lunarDay = LunarDay.day();
        final boolean dark = this instanceof DarkMoonWatchStyle;
        final int[] frames = dark ? DARK_FRAMES : LIGHT_FRAMES;
        if (lunarDay >= 29 || lunarDay == 1) {
            moonPhase.setImageResource(frames[0]);
            return;
        }
        for (int i = 1; i < 8; i++) {
            if (lunarDay > DURATION[i - 1] && lunarDay <= DURATION[i]) {
                moonPhase.setImageResource(frames[i]);
                return;
            }
        }
    }
}
