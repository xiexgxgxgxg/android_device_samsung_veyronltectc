/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.style.PearlGoldWatchStyle).
 */

package org.lineageos.coverclock.style;

import android.content.Context;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.animation.Animation;
import android.view.animation.Interpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.lineageos.coverclock.R;
import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.widget.AnalogClock;
import org.lineageos.coverclock.widget.FanShapeTextView;

import java.util.Calendar;

public class PearlGoldWatchStyle extends WatchStyle {

    private TextView date1;
    private TextView date2;
    private FanShapeTextView fanShapeName;
    private Typeface mKaitiTypeface;

    public PearlGoldWatchStyle(Context context) {
        super(context);
    }

    @Override
    public void initWatchView() {
        mActivity.setContentView(R.layout.clock09_layout);
        mLayout = findViewById(R.id.clock09);
        signature = findViewById(R.id.clock09_name);
        fanShapeName = findViewById(R.id.clock09_fanshape_name);
        fanShapeName.setFanShapeTextViewPath(540.0f, 887.0f, 765.0f, 90.0f, Path.Direction.CW);
        fanShapeName.setFanShapeTypeface(mTypefaces[1]);
        fanShapeName.setVisibility(android.view.View.VISIBLE);
        mClock = findViewById(R.id.clock09_analogclock);
        mClock.setWatchStyle(5);
    }

    @Override
    protected void playSelfAnimation() {
        playViewAnim(R.anim.anim_pearlgold01, R.id.pearlgold_wheel_img_01);
        playViewAnim(R.anim.anim_pearlgold02, R.id.pearlgold_wheel_img_02);
        playViewAnim(R.anim.anim_pearlgold03, R.id.pearlgold_wheel_img_03);
        playViewAnim(R.anim.anim_pearlgold04, R.id.pearlgold_wheel_img_04);
        playViewAnim(R.anim.anim_pearlgold06, R.id.pearlgold_wheel_img_06);
        playViewAnim(R.anim.anim_pearlgold07, R.id.pearlgold_wheel_img_07);
        playViewAnim(R.anim.anim_pearl_balance02, R.id.pearlgold_balance_02);
        playViewAnim(R.anim.anim_pearl_balance03, R.id.pearlgold_balance_03);

        final int second = mCalendar.get(Calendar.SECOND);
        Interpolator lin = new LinearInterpolator();
        Animation rotate = new RotateAnimation((second / 60.0f) * 360.0f,
                ((second / 60.0f) * 360.0f) + 360.0f,
                Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
        rotate.setDuration(60000L);
        rotate.setInterpolator(lin);
        rotate.setRepeatCount(-1);
        ImageView secondHand = findViewById(R.id.second);
        secondHand.startAnimation(rotate);

        date1 = findViewById(R.id.date_1);
        date2 = findViewById(R.id.date_2);
        final int monthDay = mCalendar.get(Calendar.DAY_OF_MONTH);
        date1.setText(String.valueOf(monthDay / 10));
        date2.setText(String.valueOf(monthDay % 10));
    }

    @Override
    protected void customDisplay() {
        signature.setVisibility(android.view.View.INVISIBLE);
        displayFanShapeSignature();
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
}
