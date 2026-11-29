/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Ported from Samsung PremiumWatch (com.sec.android.app.premiumwatch.widget.FanShapeTextView).
 */

package org.lineageos.coverclock.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.widget.TextView;

/** Draws the signature text on a circular arc, exactly like the stock widget. */
public class FanShapeTextView extends TextView {

    private final Paint mTextPaint = new Paint();
    private Path mPath;
    private float mCenterX = 540.0f;
    private float mCenterY = 972.0f;
    private float mRadius = 400.0f;
    private float mRotateAngle = -90.0f;
    private Path.Direction mDirection = Path.Direction.CCW;
    private String mText;
    private Typeface mTypeface;

    public FanShapeTextView(Context context) {
        super(context);
        init();
    }

    public FanShapeTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FanShapeTextView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        mTextPaint.setColor(0xFF988766);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setAntiAlias(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mPath == null) {
            mPath = new Path();
            RectF rectF = new RectF(mCenterX - mRadius, mCenterY - mRadius,
                    mCenterX + mRadius, mCenterY + mRadius);
            mPath.addOval(rectF, mDirection);
        }
        mTextPaint.setTextSize(55.0f);
        if (mTypeface != null) {
            mTextPaint.setTypeface(mTypeface);
        }
        mText = mText != null ? mText : "";
        canvas.rotate(mRotateAngle, mCenterX, mCenterY);
        canvas.drawTextOnPath(mText, mPath, 0.0f, -10.0f, mTextPaint);
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        mText = text != null ? text.toString() : "";
        invalidate();
    }

    @Override
    public CharSequence getText() {
        return mText != null ? mText : "";
    }

    @Override
    public void setTextColor(int textColor) {
        mTextPaint.setColor(textColor);
    }

    public void setFanShapeTextViewPath(float centerX, float centerY, float radius,
                                        float rotateAngle, Path.Direction direction) {
        mCenterX = centerX;
        mCenterY = centerY;
        mRadius = radius;
        mRotateAngle = rotateAngle;
        mDirection = direction;
        mPath = null;
    }

    public void setFanShapeTypeface(Typeface typeface) {
        mTypeface = typeface;
    }
}
