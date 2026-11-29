/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.LightMoonWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;

import org.lineageos.coverclock.R;

public class LightMoonWatchStyle extends MoonWatchStyle {

    public LightMoonWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock02_layout);
        mLayout = findViewById(R.id.clock02);
        day = findViewById(R.id.day);
        date = findViewById(R.id.date);
        signature = findViewById(R.id.clock02_name);
        moonPhase = findViewById(R.id.moonPhase);
        mClock = findViewById(R.id.clock02_analogclock);
    }

    @Override
    protected void playSelfAnimation() {
    }
}
