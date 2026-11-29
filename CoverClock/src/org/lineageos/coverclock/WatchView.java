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
import java.util.Random;
import java.util.TimeZone;

/**
 * Analog watch face modelled on the stock PremiumWatch styles.
 *
 * The stock faces are QMG (Samsung's private image format, decoded by their
 * Skia fork) so the dial is drawn from scratch here.  Several colour schemes
 * are provided, selectable from the CoverClock settings screen.
 */
public class WatchView extends View {

    private static final String TAG = "CoverClock";

    public static final int STYLE_PEARL_GOLD = 0;
    public static final int STYLE_TITAN_BLACK = 1;
    public static final int STYLE_MOON_LIGHT = 2;
    public static final int STYLE_MOON_DARK = 3;
    public static final int STYLE_SAWTOOTH = 4;
    public static final int STYLE_DUAL = 5;
    public static final int STYLE_COUNT = 6;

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
    private float mCrtProgress;

    private int mStyle = STYLE_PEARL_GOLD;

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

    public void setStyle(int style) {
        if (style < 0 || style >= STYLE_COUNT) {
            style = STYLE_PEARL_GOLD;
        }
        if (mStyle != style) {
            mStyle = style;
            invalidate();
        }
    }

    public int getStyle() {
        return mStyle;
    }

    public static String styleName(int style) {
        switch (style) {
            case STYLE_TITAN_BLACK:
                return "Titan Black";
            case STYLE_MOON_LIGHT:
                return "Moon Light";
            case STYLE_MOON_DARK:
                return "Moon Dark";
            case STYLE_SAWTOOTH:
                return "Sawtooth";
            case STYLE_DUAL:
                return "Dual Clock";
            case STYLE_PEARL_GOLD:
            default:
                return "Pearl Gold";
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

    /**
     * Electron-beam style screen-off: the whole frame collapses into a bright
     * horizontal line which then shrinks to a point (the stock display power
     * controller uses an "electron beam" level for its screen-off transition).
     */
    public void playScreenOff(final Runnable endAction) {
        if (mExiting) {
            return;
        }
        mExiting = true;
        setRunning(false);
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(640L);
        animator.setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f));
        animator.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator animation) {
                mCrtProgress = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                endAction.run();
            }
        });
        animator.start();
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

        String dbgCrt = android.os.SystemProperties.get("debug.coverclock.crt", "");
        if (!dbgCrt.isEmpty()) {
            try {
                mCrtProgress = Float.parseFloat(dbgCrt);
            } catch (Throwable ignored) {
            }
        }
        final boolean crt = mCrtProgress > 0f;
        if (crt) {
            float sy = Math.max(0.008f, 1f - mCrtProgress * 0.99f);
            float sx = mCrtProgress < 0.60f ? 1f
                    : Math.max(0.01f, 1f - (mCrtProgress - 0.60f) * 2.5f);
            canvas.save();
            canvas.scale(sx, sy, mCx, mCy);
        }

        drawBackground(canvas);
        drawBezel(canvas);
        drawDial(canvas);
        drawStars(canvas);
        drawGears(canvas, t);
        drawMarkers(canvas);
        drawSignature(canvas);
        drawMoonWindow(canvas);
        drawDateWindow(canvas, cal);
        if (mStyle == STYLE_PEARL_GOLD) {
            drawTourbillon(canvas, t);
        }
        if (mStyle == STYLE_DUAL) {
            drawDualRows(canvas, cal);
        }
        drawHands(canvas, cal);
        if (mStyle != STYLE_DUAL) {
            drawFooter(canvas, cal);
        }
        drawGlass(canvas);

        if (crt) {
            canvas.restore();
            final int alpha = (int) (220 * Math.min(1f, mCrtProgress * 1.8f));
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor((alpha << 24) | 0xFFFFFF);
            final float half = Math.max(1.5f, mR * 0.006f * (1f - mCrtProgress));
            canvas.drawRect(0, mCy - half, getWidth(), mCy + half, mPaint);
        }

        if (mRunning) {
            postInvalidateOnAnimation();
        }
    }

    // ------------------------------------------------------------------ styles

    private boolean isDarkDial() {
        return mStyle == STYLE_TITAN_BLACK || mStyle == STYLE_MOON_DARK;
    }

    private boolean hasMoon() {
        return mStyle == STYLE_MOON_LIGHT || mStyle == STYLE_MOON_DARK;
    }

    private int[] bezelColors() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return new int[]{0xFF2A2A2A, 0xFFEDEDED, 0xFF8A8A8A, 0xFFFFFFFF,
                        0xFF3A3A3A, 0xFFEDEDED, 0xFF8A8A8A, 0xFFFFFFFF, 0xFF2A2A2A};
            case STYLE_MOON_LIGHT:
                return new int[]{0xFF6A6A6A, 0xFFFFFFFF, 0xFFB0B0B0, 0xFFFFFFFF,
                        0xFF808080, 0xFFFFFFFF, 0xFFB0B0B0, 0xFFFFFFFF, 0xFF6A6A6A};
            case STYLE_MOON_DARK:
                return new int[]{0xFF2A3550, 0xFFB8C8E8, 0xFF6070A0, 0xFFE0E8FF,
                        0xFF3A4560, 0xFFB8C8E8, 0xFF6070A0, 0xFFE0E8FF, 0xFF2A3550};
            case STYLE_SAWTOOTH:
                return new int[]{0xFF2E2E2E, 0xFFE8E8E8, 0xFF808080, 0xFFF8F8F8,
                        0xFF3A3A3A, 0xFFE8E8E8, 0xFF808080, 0xFFF8F8F8, 0xFF2E2E2E};
            case STYLE_DUAL:
                return new int[]{0xFF2A3550, 0xFFC0D0F0, 0xFF6070A0, 0xFFE8F0FF,
                        0xFF3A4560, 0xFFC0D0F0, 0xFF6070A0, 0xFFE8F0FF, 0xFF2A3550};
            case STYLE_PEARL_GOLD:
            default:
                return new int[]{0xFF7A5C16, 0xFFF3DFA0, 0xFFB08A2E, 0xFFFFF0C2,
                        0xFF8A6A18, 0xFFF3DFA0, 0xFFB08A2E, 0xFFFFF0C2, 0xFF7A5C16};
        }
    }

    private int dialColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFF121214;
            case STYLE_MOON_LIGHT:
                return 0xFFF7F3E8;
            case STYLE_MOON_DARK:
                return 0xFF0B1224;
            case STYLE_SAWTOOTH:
                return 0xFF141416;
            case STYLE_DUAL:
                return 0xFF0E1626;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFFFFFEF9;
        }
    }

    private int numeralColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFFE6E0D0;
            case STYLE_MOON_LIGHT:
                return 0xFF3A3F4A;
            case STYLE_MOON_DARK:
                return 0xFFC0D0F0;
            case STYLE_SAWTOOTH:
                return 0xFFD8D8D8;
            case STYLE_DUAL:
                return 0xFFC8D4F0;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFF6E5313;
        }
    }

    private int signatureColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFFD9D2C0;
            case STYLE_MOON_LIGHT:
                return 0xFF6A7080;
            case STYLE_MOON_DARK:
                return 0xFFA0B4E0;
            case STYLE_SAWTOOTH:
                return 0xFFC0C0C0;
            case STYLE_DUAL:
                return 0xFFA8B8E0;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFF8A6A18;
        }
    }

    private int pearlColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFFF0F0F0;
            case STYLE_MOON_LIGHT:
                return 0xFFFFFFFF;
            case STYLE_MOON_DARK:
                return 0xFFD0D8F0;
            case STYLE_SAWTOOTH:
                return 0xFFE0E0E0;
            case STYLE_DUAL:
                return 0xFFD0D8F0;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFFF8EFDD;
        }
    }

    private int[] gearColors() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return new int[]{0xFFF2F2F2, 0xFFBFBFBF, 0xFF6E6E6E};
            case STYLE_MOON_LIGHT:
                return new int[]{0xFFE8E8E8, 0xFFB0B8C8, 0xFF6A7488};
            case STYLE_MOON_DARK:
                return new int[]{0xFFC0D0F0, 0xFF8090C0, 0xFF405070};
            case STYLE_SAWTOOTH:
                return new int[]{0xFFE8E8E8, 0xFFB0B0B0, 0xFF606060};
            case STYLE_DUAL:
                return new int[]{0xFFC0D0F0, 0xFF8090C0, 0xFF405070};
            case STYLE_PEARL_GOLD:
            default:
                return new int[]{0xFFF7E3A8, 0xFFD9B65C, 0xFF9A7620};
        }
    }

    private int gearEdgeColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFF3A3A3A;
            case STYLE_MOON_LIGHT:
                return 0xFF4A5568;
            case STYLE_MOON_DARK:
                return 0xFF2A3550;
            case STYLE_SAWTOOTH:
                return 0xFF2E2E2E;
            case STYLE_DUAL:
                return 0xFF2A3550;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFF6E5313;
        }
    }

    private int[] handColors() {
        switch (mStyle) {
            case STYLE_MOON_LIGHT:
                return new int[]{0xFFF8F8F8, 0xFFC8D0E0, 0xFF707A90, 0xFF3A4048};
            case STYLE_MOON_DARK:
                return new int[]{0xFFE8F0FF, 0xFFB0C4E8, 0xFF7080B0, 0xFF405070};
            case STYLE_SAWTOOTH:
                return new int[]{0xFFF9E9B4, 0xFFE3C471, 0xFFA68128, 0xFF7A5C16};
            case STYLE_DUAL:
                return new int[]{0xFFE8F0FF, 0xFFB0C4E8, 0xFF7080B0, 0xFF405070};
            case STYLE_TITAN_BLACK:
            case STYLE_PEARL_GOLD:
            default:
                return new int[]{0xFFF9E9B4, 0xFFE3C471, 0xFFA68128, 0xFF7A5C16};
        }
    }

    private int handEdgeColor() {
        switch (mStyle) {
            case STYLE_MOON_LIGHT:
                return 0x994A5568;
            case STYLE_MOON_DARK:
                return 0x992A3550;
            case STYLE_SAWTOOTH:
                return 0x996E5313;
            case STYLE_DUAL:
                return 0x992A3550;
            case STYLE_TITAN_BLACK:
            case STYLE_PEARL_GOLD:
            default:
                return 0x996E5313;
        }
    }

    private int dateBgColor() {
        switch (mStyle) {
            case STYLE_TITAN_BLACK:
                return 0xFF0A0A0A;
            case STYLE_MOON_DARK:
                return 0xFF0A1020;
            case STYLE_MOON_LIGHT:
                return 0xFFFFFFFF;
            case STYLE_SAWTOOTH:
                return 0xFF0A0A0A;
            case STYLE_DUAL:
                return 0xFF0A1020;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFFFFFDF6;
        }
    }

    private int dateStrokeColor() {
        switch (mStyle) {
            case STYLE_MOON_LIGHT:
                return 0xFF6A7488;
            case STYLE_MOON_DARK:
                return 0xFF8090C0;
            case STYLE_SAWTOOTH:
                return 0xFFB08A2E;
            case STYLE_DUAL:
                return 0xFF8090C0;
            case STYLE_TITAN_BLACK:
            case STYLE_PEARL_GOLD:
            default:
                return 0xFFB08A2E;
        }
    }

    private int dateTextColor() {
        switch (mStyle) {
            case STYLE_MOON_LIGHT:
                return 0xFF2A2A2A;
            case STYLE_SAWTOOTH:
                return 0xFFF0E6C8;
            case STYLE_DUAL:
                return 0xFFD0E0FF;
            case STYLE_TITAN_BLACK:
            case STYLE_MOON_DARK:
                return 0xFFF0E6C8;
            case STYLE_PEARL_GOLD:
            default:
                return 0xFF2A2118;
        }
    }

    // ---------------------------------------------------------------- background

    private void drawBackground(Canvas c) {
        final int top = isDarkDial() ? 0xFF08090C : 0xFF16130E;
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new LinearGradient(0, 0, 0, getHeight(),
                top, 0xFF000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);

        final int glow = mStyle == STYLE_MOON_DARK ? 0x22506AA0
                : (mStyle == STYLE_MOON_LIGHT ? 0x22607AA0 : 0x3AA67C2E);
        mPaint.setShader(new RadialGradient(mCx, mCy, mR * 1.9f,
                glow, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);
    }

    private void drawBezel(Canvas c) {
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0x77000000);
        c.drawCircle(mCx, mCy + mR * 0.025f, mR * 1.02f, mPaint);
        mPaint.setColor(0x33000000);
        c.drawCircle(mCx, mCy + mR * 0.045f, mR * 1.07f, mPaint);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.055f);
        mPaint.setShader(new SweepGradient(mCx, mCy, bezelColors(),
                new float[]{0f, 0.12f, 0.25f, 0.38f, 0.5f, 0.62f, 0.75f, 0.88f, 1f}));
        c.drawCircle(mCx, mCy, mR * 0.968f, mPaint);
        mPaint.setShader(null);

        if (mStyle == STYLE_SAWTOOTH) {
            drawSawTeeth(c);
        } else {
            for (int i = 0; i < 72; i++) {
                double a = Math.toRadians(i * 5.0);
                float x = mCx + (float) (Math.cos(a) * mR * 0.902f);
                float y = mCy + (float) (Math.sin(a) * mR * 0.902f);
                mPaint.setColor(pearlColor());
                c.drawCircle(x, y, mR * 0.0095f, mPaint);
                mPaint.setColor(0x66FFFFFF);
                c.drawCircle(x - mR * 0.0025f, y - mR * 0.0025f, mR * 0.0035f, mPaint);
            }
        }
    }

    private void drawDial(Canvas c) {
        final float dr = mR * 0.878f;

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(null);
        mPaint.setColor(dialColor());
        c.drawCircle(mCx, mCy, dr, mPaint);

        final int hl = isDarkDial() ? 0x26FFFFFF : 0x33FFFFFF;
        mPaint.setShader(new RadialGradient(mCx, mCy - dr * 0.25f, dr * 1.15f,
                new int[]{hl, 0x00000000, 0x22000000},
                new float[]{0f, 0.60f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(mCx, mCy, dr, mPaint);
        mPaint.setShader(null);

        final int lineColor = isDarkDial() ? 0x14FFFFFF : 0x0C6E5313;
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1.1f);
        mPaint.setColor(lineColor);
        for (int i = 0; i < 360; i += 2) {
            double a = Math.toRadians(i);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            c.drawLine(mCx + ca * dr * 0.30f, mCy + sa * dr * 0.30f,
                    mCx + ca * dr * 0.97f, mCy + sa * dr * 0.97f, mPaint);
        }
        mPaint.setColor(isDarkDial() ? 0x1CFFFFFF : 0x146E5313);
        for (int i = 0; i < 720; i += 3) {
            double a = Math.toRadians(i);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            c.drawLine(mCx + ca * dr * 0.06f, mCy + sa * dr * 0.06f,
                    mCx + ca * dr * 0.30f, mCy + sa * dr * 0.30f, mPaint);
        }

        final int ring = isDarkDial() ? 0x55A0B8E0 : 0x55A5842F;
        mPaint.setStrokeWidth(2.2f);
        mPaint.setColor(ring);
        c.drawCircle(mCx, mCy, dr * 0.955f, mPaint);
        c.drawCircle(mCx, mCy, dr * 0.610f, mPaint);
        mPaint.setStrokeWidth(1.2f);
        mPaint.setColor(isDarkDial() ? 0x33A0B8E0 : 0x336E5313);
        c.drawCircle(mCx, mCy, dr * 0.600f, mPaint);

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new RadialGradient(mCx, mCy, dr,
                new int[]{0x00000000, 0x00000000, 0x3A000000},
                new float[]{0f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(mCx, mCy, dr, mPaint);
        mPaint.setShader(null);
    }

    private void drawStars(Canvas c) {
        if (mStyle != STYLE_MOON_DARK) {
            return;
        }
        final float dr = mR * 0.878f;
        Random rnd = new Random(0xC0FFEE);
        c.save();
        mClipPath.reset();
        mClipPath.addCircle(mCx, mCy, dr * 0.95f, Path.Direction.CW);
        c.clipPath(mClipPath);
        for (int i = 0; i < 70; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double r = 0.18 + rnd.nextDouble() * 0.72;
            float x = mCx + (float) (Math.cos(a) * dr * r);
            float y = mCy + (float) (Math.sin(a) * dr * r);
            int alpha = 40 + rnd.nextInt(150);
            mPaint.setColor((alpha << 24) | 0xE0E8FF);
            c.drawCircle(x, y, mR * (0.0015f + rnd.nextFloat() * 0.0035f), mPaint);
        }
        c.restore();
    }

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
        final int[] gear = gearColors();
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
                new int[]{gear[0], gear[1], gear[2]},
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(mGearPath, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(Math.max(1.5f, r * 0.02f));
        mPaint.setColor(gearEdgeColor());
        c.drawPath(mGearPath, mPaint);

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(gear[1]);
        c.drawCircle(0f, 0f, r * 0.40f, mPaint);
        mPaint.setColor(isDarkDial() ? 0xFF10131A : 0xFF3A2D12);
        c.drawCircle(0f, 0f, r * 0.20f, mPaint);

        c.restore();
    }

    private void drawMarkers(Canvas c) {
        final float radius = mR * 0.700f;
        final String[] numerals = {"XII", "I", "II", "III", "IV", "V",
                "VI", "VII", "VIII", "IX", "X", "XI"};
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTextSize(mR * 0.078f);
        mText.setLetterSpacing(0.05f);
        mText.setColor(numeralColor());

        for (int i = 0; i < 12; i++) {
            if (i == 2) {
                continue; // date window
            }
            if (i == 5 && hasMoon()) {
                continue; // moon phase window
            }
            double a = Math.toRadians(i * 30 - 90);
            float x = mCx + (float) (Math.cos(a) * radius);
            float y = mCy + (float) (Math.sin(a) * radius);
            c.drawText(numerals[i], x, y + mText.getTextSize() * 0.33f, mText);
        }
        mText.setLetterSpacing(0f);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.004f);
        for (int i = 0; i < 60; i++) {
            double a = Math.toRadians(i * 6 - 90);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            float r1 = mR * (i % 5 == 0 ? 0.845f : 0.858f);
            float r2 = mR * 0.888f;
            mPaint.setColor(i % 5 == 0 ? numeralColor() : (numeralColor() & 0x66FFFFFF));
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
        mText.setColor(signatureColor());
        mText.setLetterSpacing(0.10f);

        mPathMeasure.setPath(mPath, false);
        float len = mPathMeasure.getLength();
        float tw = mText.measureText(mSignature);
        float offset = Math.max(0f, (len - tw) / 2f);
        c.drawTextOnPath(mSignature, mPath, offset, 0f, mText);
        mText.setLetterSpacing(0f);

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(numeralColor());
        float[] pos = new float[2];
        mPathMeasure.getPosTan(offset * 0.35f, pos, null);
        c.drawCircle(pos[0], pos[1], mR * 0.008f, mPaint);
        mPathMeasure.getPosTan(len - offset * 0.35f, pos, null);
        c.drawCircle(pos[0], pos[1], mR * 0.008f, mPaint);
    }

    private void drawMoonWindow(Canvas c) {
        if (!hasMoon()) {
            return;
        }
        final float mx = mCx;
        final float my = mCy + mR * 0.560f;
        final float mr = mR * 0.155f;

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(mStyle == STYLE_MOON_DARK ? 0xFF060B18 : 0xFF0B1B3A);
        c.drawCircle(mx, my, mr, mPaint);

        Random rnd = new Random(42);
        for (int i = 0; i < 14; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double r = rnd.nextDouble() * mr * 0.85;
            mPaint.setColor(0x88E8F0FF);
            c.drawCircle(mx + (float) (Math.cos(a) * r), my + (float) (Math.sin(a) * r),
                    mR * 0.0018f, mPaint);
        }

        mPaint.setColor(0xFFF0ECD8);
        c.drawCircle(mx - mr * 0.12f, my - mr * 0.05f, mr * 0.62f, mPaint);
        mPaint.setColor(mStyle == STYLE_MOON_DARK ? 0xFF060B18 : 0xFF0B1B3A);
        c.drawCircle(mx + mr * 0.10f, my - mr * 0.14f, mr * 0.60f, mPaint);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.006f);
        mPaint.setColor(numeralColor() & 0x88FFFFFF);
        c.drawCircle(mx, my, mr, mPaint);
    }

    private void drawDateWindow(Canvas c, Calendar cal) {
        final double a = Math.toRadians(-32);
        final float dx = mCx + (float) (Math.cos(a) * mR * 0.565f);
        final float dy = mCy + (float) (Math.sin(a) * mR * 0.565f);
        final float w = mR * 0.170f;
        final float h = mR * 0.130f;

        mRect.set(dx - w / 2f, dy - h / 2f, dx + w / 2f, dy + h / 2f);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(dateBgColor());
        c.drawRoundRect(mRect, mR * 0.020f, mR * 0.020f, mPaint);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.007f);
        mPaint.setColor(dateStrokeColor());
        c.drawRoundRect(mRect, mR * 0.020f, mR * 0.020f, mPaint);

        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTextSize(mR * 0.092f);
        mText.setColor(dateTextColor());
        String day = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
        c.drawText(day, dx, dy + mText.getTextSize() * 0.34f, mText);

        if (mStyle == STYLE_SAWTOOTH) {
            Calendar prev = (Calendar) cal.clone();
            prev.add(Calendar.DAY_OF_MONTH, -1);
            Calendar next = (Calendar) cal.clone();
            next.add(Calendar.DAY_OF_MONTH, 1);
            mText.setTextSize(mR * 0.036f);
            mText.setColor(0x99C0C0C0);
            c.drawText(String.valueOf(prev.get(Calendar.DAY_OF_MONTH)),
                    dx - w * 0.78f, dy + mText.getTextSize() * 0.34f, mText);
            c.drawText(String.valueOf(next.get(Calendar.DAY_OF_MONTH)),
                    dx + w * 0.78f, dy + mText.getTextSize() * 0.34f, mText);
        }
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

        c.save();
        c.rotate(secondAngle, mCx, mCy);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.007f);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setColor(handColors()[2]);
        c.drawLine(mCx, mCy + mR * 0.130f, mCx, mCy - mR * 0.730f, mPaint);
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(handColors()[1]);
        c.drawCircle(mCx, mCy - mR * 0.560f, mR * 0.016f, mPaint);
        mPaint.setColor(handColors()[2]);
        c.drawCircle(mCx, mCy + mR * 0.100f, mR * 0.022f, mPaint);
        c.restore();

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(handColors()[1]);
        c.drawCircle(mCx, mCy, mR * 0.042f, mPaint);
        mPaint.setColor(gearEdgeColor());
        c.drawCircle(mCx, mCy, mR * 0.030f, mPaint);
        mPaint.setColor(0xFF2C3E8F);
        c.drawCircle(mCx, mCy, mR * 0.013f, mPaint);
    }

    private void drawLeafHand(Canvas c, float angleDeg, float length, float width) {
        final int[] hand = handColors();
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
                new int[]{hand[0], hand[1], hand[2], hand[3]},
                null, Shader.TileMode.CLAMP));
        c.drawPath(mPath, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.004f);
        mPaint.setColor(handEdgeColor());
        c.drawPath(mPath, mPaint);

        c.restore();
    }

    private void drawFooter(Canvas c, Calendar cal) {
        final float y = mCy + mR * 1.155f;
        String weekday = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG,
                Locale.ENGLISH).toUpperCase(Locale.ENGLISH);
        String month = cal.getDisplayName(Calendar.MONTH, Calendar.LONG,
                Locale.ENGLISH).toUpperCase(Locale.ENGLISH);

        mText.setTextAlign(Paint.Align.CENTER);
        int c1 = isDarkDial() ? 0xAAE0E8FF : 0xAAE3C471;
        int c2 = isDarkDial() ? 0x66C0D0F0 : 0x66F3DFA0;
        mText.setColor(c1);
        mText.setTextSize(mR * 0.040f);
        mText.setLetterSpacing(0.35f);
        c.drawText(weekday, mCx, y, mText);

        mText.setColor(c2);
        mText.setTextSize(mR * 0.032f);
        mText.setLetterSpacing(0.30f);
        c.drawText(month + "  " + cal.get(Calendar.DAY_OF_MONTH), mCx, y + mR * 0.075f, mText);
        mText.setLetterSpacing(0f);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1.5f);
        mPaint.setColor(c2 & 0x55FFFFFF);
        c.drawLine(mCx - mR * 0.16f, y - mR * 0.055f, mCx + mR * 0.16f, y - mR * 0.055f, mPaint);
    }

    private void drawGlass(Canvas c) {
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.035f);
        mPaint.setShader(new SweepGradient(mCx, mCy,
                new int[]{0x00FFFFFF, 0x22FFFFFF, 0x00FFFFFF},
                new float[]{0.55f, 0.68f, 0.80f}));
        c.drawCircle(mCx, mCy, mR * 0.930f, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setShader(new RadialGradient(mCx, getHeight() * 0.5f, mR * 2.2f,
                new int[]{0x00000000, 0x00000000, 0x66000000},
                new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, getWidth(), getHeight(), mPaint);
        mPaint.setShader(null);
    }


    private void drawSawTeeth(Canvas c) {
        final int n = 60;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(i * 360.0 / n - 90);
            double half = Math.toRadians(0.55 * 360.0 / n);
            float rOut = mR * 0.930f;
            float rIn = mR * 0.900f;
            float x0 = mCx + (float) (Math.cos(a - half) * rIn);
            float y0 = mCy + (float) (Math.sin(a - half) * rIn);
            float x1 = mCx + (float) (Math.cos(a) * rOut);
            float y1 = mCy + (float) (Math.sin(a) * rOut);
            float x2 = mCx + (float) (Math.cos(a + half) * rIn);
            float y2 = mCy + (float) (Math.sin(a + half) * rIn);
            mPath.reset();
            mPath.moveTo(x0, y0);
            mPath.lineTo(x1, y1);
            mPath.lineTo(x2, y2);
            mPath.close();
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(0xFFD8D8D8);
            c.drawPath(mPath, mPaint);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1.2f);
            mPaint.setColor(0xFF3A3A3A);
            c.drawPath(mPath, mPaint);
        }
    }

    private void drawDualRows(Canvas c, Calendar cal) {
        final float w = getWidth();
        final float h = getHeight();

        String dualCity = "LONDON";
        String dualTz = "Europe/London";
        try {
            String name = Settings.System.getString(getContext().getContentResolver(),
                    "premium_watch_dualclock_cityname");
            String tz = Settings.System.getString(getContext().getContentResolver(),
                    "premium_watch_dualclock_timezoneid");
            if (name != null && !name.isEmpty()) {
                dualCity = name.toUpperCase(Locale.ENGLISH);
            }
            if (tz != null && !tz.isEmpty()) {
                dualTz = tz;
            }
        } catch (Throwable t) {
            Log.w(TAG, "dual clock settings", t);
        }

        String localTz = java.util.TimeZone.getDefault().getID();
        String localCity = localTz.contains("/")
                ? localTz.substring(localTz.lastIndexOf('/') + 1).replace('_', ' ').toUpperCase(Locale.ENGLISH)
                : "LOCAL";

        Calendar dual = Calendar.getInstance(java.util.TimeZone.getTimeZone(dualTz));
        String localTime = String.format(Locale.US, "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
        String dualTime = String.format(Locale.US, "%02d:%02d",
                dual.get(Calendar.HOUR_OF_DAY), dual.get(Calendar.MINUTE));

        drawDualRow(c, localCity, localTime, cal, w, h * 0.095f);
        drawDualRow(c, dualCity, dualTime, dual, w, h * 0.905f);
    }

    private void drawDualRow(Canvas c, String city, String time, Calendar t, float w, float y) {
        final boolean day = t.get(Calendar.HOUR_OF_DAY) >= 6 && t.get(Calendar.HOUR_OF_DAY) < 18;
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(day ? 0xFFE3C471 : 0xFF8FA8E0);
        c.drawCircle(w * 0.135f, y - w * 0.008f, w * 0.010f, mPaint);

        mText.setTextAlign(Paint.Align.LEFT);
        mText.setTextSize(w * 0.030f);
        mText.setColor(0xFFA8B8E0);
        mText.setLetterSpacing(0.25f);
        c.drawText(city, w * 0.165f, y, mText);
        mText.setLetterSpacing(0f);

        mText.setTextAlign(Paint.Align.RIGHT);
        mText.setTextSize(w * 0.034f);
        mText.setColor(0xFFE8F0FF);
        c.drawText(time, w * 0.865f, y, mText);
    }

    /**
     * Pearl Gold exposes its balance wheel (pearlgold_balance_01..04 in the
     * stock layout) at the 4-5 o'clock position; draw a spinning tourbillon
     * there to match the stock face.
     */
    private void drawTourbillon(Canvas c, float t) {
        final float tx = mCx + mR * 0.300f;
        final float ty = mCy + mR * 0.265f;
        final float tr = mR * 0.185f;

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFF0A0A0C);
        c.drawCircle(tx, ty, tr, mPaint);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mR * 0.016f);
        mPaint.setShader(new SweepGradient(tx, ty,
                new int[]{0xFF7A5C16, 0xFFF3DFA0, 0xFFB08A2E, 0xFFFFF0C2, 0xFF8A6A18},
                new float[]{0f, 0.25f, 0.5f, 0.75f, 1f}));
        c.drawCircle(tx, ty, tr * 0.92f, mPaint);
        mPaint.setShader(null);

        mPaint.setStrokeWidth(mR * 0.006f);
        mPaint.setColor(0xFFE3C471);
        c.save();
        c.rotate(t * 40f, tx, ty);
        c.drawCircle(tx, ty, tr * 0.62f, mPaint);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(i * 120);
            c.drawLine(tx, ty, tx + (float) Math.cos(a) * tr * 0.62f,
                    ty + (float) Math.sin(a) * tr * 0.62f, mPaint);
        }
        c.restore();

        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(0xFF2C6ED0);
        c.drawCircle(tx, ty, mR * 0.014f, mPaint);
        mPaint.setColor(0x88FFFFFF);
        c.drawCircle(tx - mR * 0.004f, ty - mR * 0.004f, mR * 0.005f, mPaint);
    }
}
