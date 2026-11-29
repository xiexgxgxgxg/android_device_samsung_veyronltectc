/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.DarkMoonWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;

import org.lineageos.coverclock.R;

public class DarkMoonWatchStyle extends MoonWatchStyle {

    public DarkMoonWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock01_layout);
        mLayout = findViewById(R.id.clock01);
        signature = findViewById(R.id.clock01_name);
        date = findViewById(R.id.date);
        moonPhase = findViewById(R.id.moonPhase);
        mClock = findViewById(R.id.clock01_analogclock);
        mClock.setWatchStyle(2);
    }

    @Override
    protected void playSelfAnimation() {
    }
}
