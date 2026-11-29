/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.lineageos.coverclock.util.PremWatch;
import org.lineageos.coverclock.util.WeatherRepository;

/**
 * 系统设置 → 显示 → 高级动画手表.
 * 使用原厂 Settings.System 键名，切换后下次合盖立即生效。
 */
public class CoverClockSettings extends Activity {

    private static final String[] STYLE_NAMES = {
            "双时钟 Dual", "珍珠金 Pearl Gold", "钛黑 Titan Black",
            "锯齿 Sawtooth", "暗月 Dark Moon", "皓月 Light Moon",
    };

    private static final String[] CITY_NAMES = {
            "BeiJing", "LonDon", "NewYork", "Tokyo", "Paris", "Sydney", "Dubai", "Moscow",
    };
    private static final String[] CITY_TZ = {
            "Asia/Shanghai", "Europe/London", "America/New_York", "Asia/Tokyo",
            "Europe/Paris", "Australia/Sydney", "Asia/Dubai", "Europe/Moscow",
    };

    private TextView mCurrentStyle;
    private TextView mSignatureRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final int pad = dp(20);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0A0A0C);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText(R.string.settings_title);
        title.setTextColor(0xFFF3DFA0);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        mCurrentStyle = new TextView(this);
        mCurrentStyle.setTextColor(0xFFB9B9B9);
        mCurrentStyle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        mCurrentStyle.setGravity(Gravity.CENTER);
        mCurrentStyle.setPadding(0, dp(4), 0, dp(12));
        root.addView(mCurrentStyle);

        Button preview = new Button(this);
        preview.setText(R.string.settings_preview);
        preview.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                Intent i = new Intent(CoverClockSettings.this, CoverClockActivity.class);
                i.putExtra("preview", true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        });
        root.addView(preview);

        addSwitch(root, R.string.settings_enable, PremWatch.enabled(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        android.provider.Settings.System.putInt(getContentResolver(),
                                PremWatch.KEY_SWITCH, checked ? 1 : 0);
                    }
                });

        addSwitch(root, R.string.settings_auto_lock, PremWatch.autoLock(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        android.provider.Settings.System.putInt(getContentResolver(),
                                PremWatch.KEY_AUTO_LOCK, checked ? 1 : 0);
                    }
                });

        addSection(root, R.string.settings_style);
        RadioGroup group = new RadioGroup(this);
        final int current = PremWatch.style(this);
        for (int i = 0; i < STYLE_NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(1000 + i);
            rb.setText(STYLE_NAMES[i]);
            rb.setTextColor(0xFFE8E8E8);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            rb.setChecked(i == current);
            group.addView(rb);
        }
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int checkedId) {
                int style = checkedId - 1000;
                android.provider.Settings.System.putInt(getContentResolver(),
                        PremWatch.KEY_STYLE, style);
                updateCurrentStyle(style);
            }
        });
        root.addView(group);

        addSwitch(root, R.string.settings_sound, PremWatch.sound(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        android.provider.Settings.System.putInt(getContentResolver(),
                                PremWatch.KEY_SOUND, checked ? 1 : 0);
                    }
                });

        addSwitch(root, R.string.settings_signature, PremWatch.signatureEnabled(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        android.provider.Settings.System.putInt(getContentResolver(),
                                PremWatch.KEY_SIGNATURE_ON, checked ? 1 : 0);
                    }
                });

        mSignatureRow = addValueRow(root, R.string.settings_signature_text,
                PremWatch.signature(this));
        mSignatureRow.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                showSignatureDialog();
            }
        });

        addValueRow(root, R.string.settings_dual_city,
                PremWatch.dualCity(this) + "  (" + PremWatch.dualTimeZone(this) + ")");
        Button city = new Button(this);
        city.setText(R.string.settings_dual_city);
        city.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                showCityPicker();
            }
        });
        root.addView(city);

        addValueRow(root, R.string.settings_weather_city, WeatherRepository.currentCity(this));
        Button weatherCity = new Button(this);
        weatherCity.setText(R.string.settings_weather_city);
        weatherCity.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                showWeatherCityPicker();
            }
        });
        root.addView(weatherCity);

        TextView hint = new TextView(this);
        hint.setText(R.string.settings_hint);
        hint.setTextColor(0xFF9A9A9A);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setPadding(0, dp(16), 0, 0);
        root.addView(hint);

        setContentView(scroll);
        updateCurrentStyle(current);
    }

    private void updateCurrentStyle(int style) {
        if (style >= 0 && style < STYLE_NAMES.length) {
            mCurrentStyle.setText(getString(R.string.settings_style) + ": " + STYLE_NAMES[style]);
        }
    }

    private void addSection(LinearLayout root, int stringRes) {
        TextView view = new TextView(this);
        view.setText(stringRes);
        view.setTextColor(0xFFF3DFA0);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        view.setPadding(0, dp(18), 0, dp(4));
        root.addView(view);
    }

    private void addSwitch(LinearLayout root, int stringRes, boolean value,
                           CompoundButton.OnCheckedChangeListener listener) {
        CheckBox box = new CheckBox(this);
        box.setText(stringRes);
        box.setTextColor(0xFFE8E8E8);
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        box.setChecked(value);
        box.setOnCheckedChangeListener(listener);
        root.addView(box);
    }

    private TextView addValueRow(LinearLayout root, int titleRes, String value) {
        TextView label = new TextView(this);
        label.setText(titleRes);
        label.setTextColor(0xFFE8E8E8);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        label.setPadding(0, dp(10), 0, 0);
        root.addView(label);

        TextView row = new TextView(this);
        row.setText(value);
        row.setTextColor(0xFFB9B9B9);
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        row.setPadding(0, dp(2), 0, dp(10));
        root.addView(row);
        return row;
    }

    /** Stock PremiumWatchEditSignature: dialog, 20 characters, save on OK. */
    private void showSignatureDialog() {
        final EditText edit = new EditText(this);
        edit.setText(PremWatch.signature(this));
        edit.setSingleLine(true);
        edit.setTextColor(0xFFE8E8E8);
        edit.setInputType(InputType.TYPE_CLASS_TEXT);
        edit.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(20)});
        if (edit.getText() != null) {
            edit.setSelection(edit.getText().length());
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_signature_text)
                .setView(edit)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String text = edit.getText() != null
                                ? edit.getText().toString().trim() : "";
                        if (!text.isEmpty()) {
                            android.provider.Settings.System.putString(getContentResolver(),
                                    PremWatch.KEY_SIGNATURE, text);
                            if (mSignatureRow != null) {
                                mSignatureRow.setText(text);
                            }
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showWeatherCityPicker() {
        final String[] names = WeatherRepository.cityNames();
        int checked = 0;
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(WeatherRepository.currentCity(this))) {
                checked = i;
                break;
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.settings_weather_city);
        builder.setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                WeatherRepository.setCity(CoverClockSettings.this, names[which]);
                dialog.dismiss();
                recreate();
            }
        });
        builder.show();
    }

    private void showCityPicker() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.settings_dual_city);
        builder.setItems(CITY_NAMES, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                android.provider.Settings.System.putString(getContentResolver(),
                        PremWatch.KEY_DUAL_CITY, CITY_NAMES[which]);
                android.provider.Settings.System.putString(getContentResolver(),
                        PremWatch.KEY_DUAL_TZ, CITY_TZ[which]);
                recreate();
            }
        });
        builder.show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
