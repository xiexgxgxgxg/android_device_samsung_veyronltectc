/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import java.util.Calendar;
import java.util.Locale;

/**
 * Hand drawn "Pearl Gold" style watch face, modelled on the stock
 * PremiumWatch default style (gold bezel, guilloche dial, exposed gear train,
 * curved signature and date window).
 */
public class WatchView extends View {

    private static final String TAG = "CoverClock";

    private static final int GOLD = 0xFFC9A227;
    private static final int GOLD_LIGHT = 0xFFF3DFA0;
    private static final int GOLD_DARK = 0xFF7A5C16;
    private static final int CREAM = 0xFFFFFBF1;
    private static final int INK = 0xFF2A2118;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final Path mGearPath = new Path();
    private final Path mClipPath = new Path();
    private final RectF mOval = new RectF();
    private final RectF mRect = new RectF();
    private final PathMeasure mPathMeasure = new PathMeasure();

    private Typeface mSerif;
    private String mSignature = "Samsung premium";

    private float mCx;
    private float mCy;
    private float mR;

    private long mStartTime;
    private boolean mRunning;
    private boolean mExiting;

    public WatchView(Context context) {
        this(context, null);
    }

    public WatchView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setBackgroundColor(Color.BLACK);
        mStartTime = SystemClock.elapsedRealtime();

        try {
            AssetManager am = getContext().getAssets();
            mSerif = Typeface.createFromAsset(am, "fonts/Georgia-BoldItalic.ttf");
        } catch (Throwable t) {
            Log.w(TAG, "fallback typeface", t);
            mSerif = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC);
        }
        mText.setTypeface(mSerif);
        mText.setColor(GOLD);

        try {
            mSignature = Settings.System.getString(getContext().getContentResolver(),
                    "premiumwatch_signature_str");
            int show = Settings.System.getInt(getContext().getContentResolver(),
                    "premium_watch_display_signature", 1);
            if (show != 1 || mSignature == null || mSignature.trim().isEmpty()) {
                mSignature = null;
            }
        } catch (Throwable t) {
            Log.w(TAG, "signature setting", t);
        }
        if (mSignature == null) {
            mSignature = "Samsung premium";
        }
    }

    public void setRunning(boolean running) {
        if (mRunning != running) {
            mRunning = running;
            if (running) {
                invalidate();
            }
        }
    }

    public void playEnter() {
        setAlpha(1f);
        setScaleX(0.94f);
        setScaleY(0.94f);
        animate().scaleX(1f).scaleY(1f)
                .setDuration(360L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
                .start();
    }

    public void playExit(final Runnable endAction) {
        if (mExiting) {
            return;
        }
        mExiting = true;
        setRunning(false);
        animate().alpha(0f).scaleX(1.05f).scaleY(1.05f)
                .setDuration(380L)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f))
                .withEndAction(endAction)
                .start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mCx = w / 2f;
        mCy = h * 0.470f;
        mR = Math.min(w * 0.480f, h * 0.330f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mR <= 0f) {
            return;
        }

        final long now = SystemClock.elapsedRealtime();
        final float t = (now - mStartTime) / 1000f;
        final Calendar cal = Calendar.getInstance();

        drawBackground(canvas);
        drawBezel(canvas);
        drawDial(canvas);
        drawGears(canvas, t);
        drawMarkers(canvas);
        drawSignature(canvas);
        drawDateWindow(canvas, cal);
        drawHands(canvas, cal);
        drawFooter(canvas, cal);
        drawGlass(canvas);

        if (mRunning) {
            postInvalidateOnAnimation();
        }
    }

    // ---------------------------------------------------------------- background

    private void drawBackground(Canvas c) {
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new LinearGradient(0, 0, 0, getHeight(),
                0xFF16130E, 0xFF030303, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);

        mPaint.setShader(new RadialGradient(mCx, mCy, mR * 1.9f,
                0x3AA67C2E, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);
    }

    private void drawBezel(Canvas c) {
        // soft drop shadow under the case
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0x77000000);
        c.drawCircle(mCx, mCy + mR * 0.025f, mR * 1.02f, mPaint);
        mPaint.setColor(0x33000000);
        c.drawCircle(mCx, mCy + mR * 0.045f, mR * 1.07f, mPaint);

        // gold bezel
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.055f);
        SweepGradient bezel = new SweepGradient(mCx, mCy,
                new int[]{0xFF7A5C16, 0xFFF3DFA0, 0xFFB08A2E, 0xFFFFF0C2,
                        0xFF8A6A18, 0xFFF3DFA0, 0xFFB08A2E, 0xFFFFF0C2, 0xFF7A5C16},
                new float[]{0f, 0.12f, 0.25f, 0.38f, 0.5f, 0.62f, 0.75f, 0.88f, 1f});
        mPaint.setShader(bezel);
        c.drawCircle(mCx, mCy, mR * 0.968f, mPaint);
        mPaint.setShader(null);

        // pearl studs
        for (int i = 0; i < 72; i++) {
            double a = Math.toRadians(i * 5.0);
            float x = mCx + (float) (Math.cos(a) * mR * 0.902f);
            float y = mCy + (float) (Math.sin(a) * mR * 0.902f);
            mPaint.setColor(0xFFF8EFDD);
            c.drawCircle(x, y, mR * 0.0095f, mPaint);
            mPaint.setColor(0x66FFFFFF);
            c.drawCircle(x - mR * 0.0025f, y - mR * 0.0025f, mR * 0.0035f, mPaint);
        }
    }

    private void drawDial(Canvas c) {
        final float dr = mR * 0.878f;

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(null);
        mPaint.setColor(0xFFFFFEF9);
        c.drawCircle(mCx, mCy, dr, mPaint);
        mPaint.setShader(new RadialGradient(mCx, mCy - dr * 0.25f, dr * 1.15f,
                new int[]{0x00FFFFFF, 0x00000000, 0x22000000},
                new float[]{0f, 0.60f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(mCx, mCy, dr, mPaint);
        mPaint.setShader(null);

        // guilloche
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1.1f);
        mPaint.setColor(0x0C8A6A18);
        for (int i = 0; i < 360; i += 2) {
            double a = Math.toRadians(i);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            c.drawLine(mCx + ca * dr * 0.30f, mCy + sa * dr * 0.30f,
                    mCx + ca * dr * 0.97f, mCy + sa * dr * 0.97f, mPaint);
        }
        mPaint.setColor(0x148A6A18);
        for (int i = 0; i < 720; i += 3) {
            double a = Math.toRadians(i);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            c.drawLine(mCx + ca * dr * 0.06f, mCy + sa * dr * 0.06f,
                    mCx + ca * dr * 0.30f, mCy + sa * dr * 0.30f, mPaint);
        }

        // chapter rings
        mPaint.setStrokeWidth(2.2f);
        mPaint.setColor(0x55A5842F);
        c.drawCircle(mCx, mCy, dr * 0.955f, mPaint);
        c.drawCircle(mCx, mCy, dr * 0.610f, mPaint);
        mPaint.setStrokeWidth(1.2f);
        mPaint.setColor(0x336E5313);
        c.drawCircle(mCx, mCy, dr * 0.600f, mPaint);

        // inner shadow
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new RadialGradient(mCx, mCy, dr,
                new int[]{0x00000000, 0x00000000, 0x3A000000},
                new float[]{0f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(mCx, mCy, dr, mPaint);
        mPaint.setShader(null);
    }

    // --------------------------------------------------------------------- gears

    private void drawGears(Canvas c, float t) {
        final float dr = mR * 0.878f;

        c.save();
        mClipPath.reset();
        mClipPath.addCircle(mCx, mCy, dr * 0.955f, Path.Direction.CW);
        c.clipPath(mClipPath);

        drawGear(c, mCx + mR * 0.150f, mCy + mR * 0.430f, mR * 0.235f, 26, 6f * t);
        drawGear(c, mCx - mR * 0.300f, mCy + mR * 0.520f, mR * 0.150f, 18, -9f * t);
        drawGear(c, mCx + mR * 0.430f, mCy + mR * 0.300f, mR * 0.112f, 14, 12f * t);
        drawGear(c, mCx - mR * 0.040f, mCy + mR * 0.680f, mR * 0.098f, 12, -15f * t);
        drawGear(c, mCx + mR * 0.360f, mCy + mR * 0.640f, mR * 0.080f, 10, 18f * t);
        drawGear(c, mCx - mR * 0.400f, mCy + mR * 0.260f, mR * 0.072f, 10, -22f * t);

        c.restore();
    }

    private void drawGear(Canvas c, float x, float y, float r, int teeth, float rot) {
        c.save();
        c.translate(x, y);
        c.rotate(rot);

        mGearPath.reset();
        final int steps = teeth * 4;
        for (int i = 0; i <= steps; i++) {
            double a = i * Math.PI * 2.0 / steps;
            int phase = i % 4;
            float rr = (phase == 0 || phase == 1) ? r : r * 0.86f;
            float px = (float) Math.cos(a) * rr;
            float py = (float) Math.sin(a) * rr;
            if (i == 0) {
                mGearPath.moveTo(px, py);
            } else {
                mGearPath.lineTo(px, py);
            }
        }
        mGearPath.close();

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new RadialGradient(0f, 0f, r * 1.05f,
                new int[]{0xFFF7E3A8, 0xFFD9B65C, 0xFF9A7620},
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(mGearPath, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(Math.max(1.5f, r * 0.02f));
        mPaint.setColor(0xFF6E5313);
        c.drawPath(mGearPath, mPaint);

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFFB08A2E);
        c.drawCircle(0f, 0f, r * 0.40f, mPaint);
        mPaint.setColor(0xFF3A2D12);
        c.drawCircle(0f, 0f, r * 0.20f, mPaint);

        c.restore();
    }

    // ------------------------------------------------------------------- markers

    private void drawMarkers(Canvas c) {
        final float radius = mR * 0.700f;
        final String[] numerals = {"XII", "I", "II", "III", "IV", "V",
                "VI", "VII", "VIII", "IX", "X", "XI"};
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTextSize(mR * 0.078f);
        mText.setLetterSpacing(0.05f);
        mText.setColor(0xFF6E5313);

        for (int i = 0; i < 12; i++) {
            if (i == 2) {
                continue; // date window lives here
            }
            double a = Math.toRadians(i * 30 - 90);
            float x = mCx + (float) (Math.cos(a) * radius);
            float y = mCy + (float) (Math.sin(a) * radius);
            c.drawText(numerals[i], x, y + mText.getTextSize() * 0.33f, mText);
        }
        mText.setLetterSpacing(0f);

        // minute ticks on the outer track
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.004f);
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6 - 90);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            float r1 = mR * (i % 5 == 0 ? 0.845f : 0.858f);
            float r2 = mR * 0.888f;
            mPaint.setColor(i % 5 == 0 ? 0xFF8A6A18 : 0x668A6A18);
            c.drawLine(mCx + ca * r1, mCy + sa * r1,
                    mCx + ca * r2, mCy + sa * r2, mPaint);
        }
    }

    private void drawSignature(Canvas c) {
        if (mSignature == null) {
            return;
        }
        final float r = mR * 0.560f;
        mOval.set(mCx - r, mCy - r, mCx + r, mCy + r);
        mPath.reset();
        mPath.addArc(mOval, 208f, 124f);

        mText.setTextAlign(Paint.Align.LEFT);
        mText.setTextSize(mR * 0.070f);
        mText.setColor(0xFF8A6A18);
        mText.setLetterSpacing(0.10f);

        mPathMeasure.setPath(mPath, false);
        float len = mPathMeasure.getLength();
        float tw = mText.measureText(mSignature);
        float offset = Math.max(0f, (len - tw) / 2f);
        c.drawTextOnPath(mSignature, mPath, offset, 0f, mText);
        mText.setLetterSpacing(0f);

        // small flourishes at both ends of the arc
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFFB08A2E);
        float[] pos = new float[2];
        mPathMeasure.getPosTan(offset * 0.35f, pos, null);
        c.drawCircle(pos[0], pos[1], mR * 0.008f, mPaint);
        mPathMeasure.getPosTan(len - offset * 0.35f, pos, null);
        c.drawCircle(pos[0], pos[1], mR * 0.008f, mPaint);
    }

    private void drawDateWindow(Canvas c, Calendar cal) {
        final double a = Math.toRadians(-32);
        final float dx = mCx + (float) (Math.cos(a) * mR * 0.565f);
        final float dy = mCy + (float) (Math.sin(a) * mR * 0.565f);
        final float w = mR * 0.170f;
        final float h = mR * 0.130f;

        mRect.set(dx - w / 2f, dy - h / 2f, dx + w / 2f, dy + h / 2f);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFFFFFDF6);
        c.drawRoundRect(mRect, mR * 0.020f, mR * 0.020f, mPaint);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.007f);
        mPaint.setColor(0xFFB08A2E);
        c.drawRoundRect(mRect, mR * 0.020f, mR * 0.020f, mPaint);

        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTextSize(mR * 0.092f);
        mText.setColor(INK);
        String day = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
        c.drawText(day, dx, dy + mText.getTextSize() * 0.34f, mText);
    }

    // --------------------------------------------------------------------- hands

    private void drawHands(Canvas c, Calendar cal) {
        final int hour = cal.get(Calendar.HOUR);
        final int minute = cal.get(Calendar.MINUTE);
        final int second = cal.get(Calendar.SECOND);
        final int millis = cal.get(Calendar.MILLISECOND);

        final float seconds = second + millis / 1000f;
        final float hourAngle = (hour + minute / 60f) * 30f;
        final float minuteAngle = (minute + seconds / 60f) * 6f;
        final float secondAngle = seconds * 6f;

        drawLeafHand(c, hourAngle, mR * 0.430f, mR * 0.036f);
        drawLeafHand(c, minuteAngle, mR * 0.630f, mR * 0.026f);

        // second hand
        c.save();
        c.rotate(secondAngle, mCx, mCy);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.007f);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setColor(0xFFB08A2E);
        c.drawLine(mCx, mCy + mR * 0.130f, mCx, mCy - mR * 0.730f, mPaint);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFFD9B45C);
        c.drawCircle(mCx, mCy - mR * 0.560f, mR * 0.016f, mPaint);
        mPaint.setColor(0xFFB08A2E);
        c.drawCircle(mCx, mCy + mR * 0.100f, mR * 0.022f, mPaint);
        c.restore();

        // center cap
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFFF3DFA0);
        c.drawCircle(mCx, mCy, mR * 0.042f, mPaint);
        mPaint.setColor(0xFF8A6A18);
        c.drawCircle(mCx, mCy, mR * 0.030f, mPaint);
        mPaint.setColor(0xFF2C3E8F);
        c.drawCircle(mCx, mCy, mR * 0.013f, mPaint);
    }

    private void drawLeafHand(Canvas c, float angleDeg, float length, float width) {
        c.save();
        c.rotate(angleDeg, mCx, mCy);

        final float tail = length * 0.16f;
        mPath.reset();
        mPath.moveTo(mCx, mCy + tail);
        mPath.cubicTo(mCx - width * 1.5f, mCy - length * 0.05f,
                mCx - width * 1.25f, mCy - length * 0.72f,
                mCx, mCy - length);
        mPath.cubicTo(mCx + width * 1.25f, mCy - length * 0.72f,
                mCx + width * 1.5f, mCy - length * 0.05f,
                mCx, mCy + tail);
        mPath.close();

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new LinearGradient(mCx, mCy - length, mCx, mCy + tail,
                new int[]{0xFFF9E9B4, 0xFFE3C471, 0xFFA68128, 0xFF7A5C16},
                null, Shader.TileMode.CLAMP));
        c.drawPath(mPath, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.004f);
        mPaint.setColor(0x996E5313);
        c.drawPath(mPath, mPaint);

        c.restore();
    }

    // -------------------------------------------------------------------- chrome

    private void drawFooter(Canvas c, Calendar cal) {
        final float y = mCy + mR * 1.155f;
        String weekday = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG,
                Locale.ENGLISH).toUpperCase(Locale.ENGLISH);
        String month = cal.getDisplayName(Calendar.MONTH, Calendar.LONG,
                Locale.ENGLISH).toUpperCase(Locale.ENGLISH);

        mText.setTextAlign(Paint.Align.CENTER);
        mText.setColor(0xAAE3C471);
        mText.setTextSize(mR * 0.040f);
        mText.setLetterSpacing(0.35f);
        c.drawText(weekday, mCx, y, mText);

        mText.setColor(0x66F3DFA0);
        mText.setTextSize(mR * 0.032f);
        mText.setLetterSpacing(0.30f);
        c.drawText(month + "  " + cal.get(Calendar.DAY_OF_MONTH), mCx, y + mR * 0.075f, mText);
        mText.setLetterSpacing(0f);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1.5f);
        mPaint.setColor(0x33F3DFA0);
        c.drawLine(mCx - mR * 0.16f, y - mR * 0.055f, mCx + mR * 0.16f, y - mR * 0.055f, mPaint);
    }

    private void drawGlass(Canvas c) {
        // specular highlight across the upper left of the crystal
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.035f);
        mPaint.setShader(new SweepGradient(mCx, mCy,
                new int[]{0x00FFFFFF, 0x22FFFFFF, 0x00FFFFFF},
                new float[]{0.55f, 0.68f, 0.80f}));
        c.drawCircle(mCx, mCy, mR * 0.930f, mPaint);
        mPaint.setShader(null);

        // gentle vignette
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new RadialGradient(mCx, getHeight() * 0.5f, mR * 2.2f,
                new int[]{0x00000000, 0x00000000, 0x66000000},
                new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);
    }
}
