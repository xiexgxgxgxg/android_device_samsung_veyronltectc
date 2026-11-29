/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

/**
 * Simple settings screen: choose the watch face style and enable/disable the
 * clock.  Values are stored in Settings.System, mirroring the stock keys where
 * possible.
 */
public class CoverClockSettings extends Activity {

    public static final String KEY_STYLE = "coverclock_style";

    private static final String[] STYLE_LABELS = {
            "珍珠金 Pearl Gold",
            "钛黑 Titan Black",
            "皓月 Moon Light",
            "暗月 Moon Dark",
            "锯齿 Sawtooth",
            "双时区 Dual Clock",
    };

    private WatchView mPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0A0A0C);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("合盖时钟");
        title.setTextColor(0xFFF3DFA0);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mPreview = new WatchView(this);
        mPreview.setStyle(readStyle());
        mPreview.setRunning(true);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        previewLp.topMargin = dp(8);
        root.addView(mPreview, previewLp);

        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.VERTICAL);
        final int current = readStyle();
        for (int i = 0; i < WatchView.STYLE_COUNT; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(1000 + i);
            rb.setText(STYLE_LABELS[i]);
            rb.setTextColor(0xFFE8E8E8);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            rb.setChecked(i == current);
            group.addView(rb);
        }
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int checkedId) {
                int style = checkedId - 1000;
                Settings.System.putInt(getContentResolver(), KEY_STYLE, style);
                if (mPreview != null) {
                    mPreview.setStyle(style);
                }
            }
        });
        root.addView(group, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        CheckBox enable = new CheckBox(this);
        enable.setText("合盖时显示时钟");
        enable.setTextColor(0xFFE8E8E8);
        enable.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        enable.setChecked(Settings.System.getInt(getContentResolver(),
                "premium_watch_switch_onoff", 1) == 1);
        enable.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Settings.System.putInt(getContentResolver(),
                        "premium_watch_switch_onoff", isChecked ? 1 : 0);
            }
        });
        root.addView(enable, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = new TextView(this);
        hint.setText("时钟显示时上滑可返回主界面");
        hint.setTextColor(0xFF9A9A9A);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.bottomMargin = dp(8);
        root.addView(hint, hintLp);

        setContentView(root);
    }

    private int readStyle() {
        try {
            return Settings.System.getInt(getContentResolver(),
                    KEY_STYLE, WatchView.STYLE_PEARL_GOLD);
        } catch (Throwable t) {
            return WatchView.STYLE_PEARL_GOLD;
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mPreview != null) {
            mPreview.setRunning(true);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mPreview != null) {
            mPreview.setRunning(false);
        }
    }
}
