/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.SawtoothWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import org.lineageos.coverclock.R;

import java.util.Calendar;
import java.util.Date;

public class SawtoothWatchStyle extends WatchStyle {

    private TextView dateBefore;
    private TextView dateAfter;

    public SawtoothWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock07_layout);
        mLayout = findViewById(R.id.clock07);
        dateBefore = findViewById(R.id.date_before);
        day = findViewById(R.id.day);
        dateAfter = findViewById(R.id.date_after);
        date = findViewById(R.id.date);
        signature = findViewById(R.id.clock07_name);
        mClock = findViewById(R.id.clock07_analogclock);
    }

    @Override
    protected void playSelfAnimation() {
        // The stock pairing is by view id order, not by resource name.
        playViewAnim(R.anim.anim_sawtooth01, R.id.sawtooth03);
        playViewAnim(R.anim.anim_sawtooth02, R.id.sawtooth04);
        playViewAnim(R.anim.anim_sawtooth03, R.id.sawtooth05);
        playViewAnim(R.anim.anim_sawtooth04, R.id.sawtooth06);
        playViewAnim(R.anim.anim_sawtooth05, R.id.sawtooth07);
        playViewAnim(R.anim.anim_sawtooth06, R.id.sawtooth08);
        playViewAnim(R.anim.anim_sawtooth07, R.id.shadow01);
        playViewAnim(R.anim.anim_sawtooth08, R.id.shadow02);
        playViewAnim(R.anim.anim_shadow01, R.id.sawtooth01);
        playViewAnim(R.anim.anim_shadow02, R.id.sawtooth02);

        final int second = mCalendar.get(Calendar.SECOND);
        Animation rotate = new RotateAnimation((second / 60.0f) * 360.0f,
                ((second / 60.0f) * 360.0f) + 360.0f,
                Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        rotate.setDuration(60000L);
        rotate.setInterpolator(new LinearInterpolator());
        rotate.setRepeatCount(-1);
        ImageView secondHand = findViewById(R.id.second);
        secondHand.startAnimation(rotate);
    }

    @Override
    protected void customDisplay() {
        final Date before = new Date(System.currentTimeMillis() + 86400000L);
        final Date after = new Date(System.currentTimeMillis() - 86400000L);
        if (dateBefore != null) {
            dateBefore.setText(DateFormat.format("d", before).toString());
        }
        if (dateAfter != null) {
            dateAfter.setText(DateFormat.format("d", after).toString());
        }
    }
}
