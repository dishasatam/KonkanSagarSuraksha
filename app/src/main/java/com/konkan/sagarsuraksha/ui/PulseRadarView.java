package com.konkan.sagarsuraksha.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.konkan.sagarsuraksha.R;

/**
 * Animated Pulsating Radar View representing live coastal scanning & hydrodynamic pings.
 * Dynamically adapts ring color and pulse rate to live risk level and rip current speed.
 */
public class PulseRadarView extends View {

    private Paint ringPaint;
    private Paint centerPaint;
    private float pulseRadius = 0f;
    private float maxRadius = 100f;
    private ValueAnimator animator;

    public PulseRadarView(Context context) {
        super(context);
        init();
    }

    public PulseRadarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PulseRadarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(3.5f);
        ringPaint.setColor(ContextCompat.getColor(getContext(), R.color.cyan_accent));

        centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerPaint.setStyle(Paint.Style.FILL);
        centerPaint.setColor(ContextCompat.getColor(getContext(), R.color.cyan_accent));

        startAnimator(1600);
    }

    private void startAnimator(long durationMs) {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(durationMs);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            pulseRadius = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    /**
     * Dynamically tunes radar color and pulse frequency to live ocean risk.
     */
    public void setLiveCondition(String riskLevel, double ripVelocity) {
        int color;
        long duration;
        if ("HIGH".equalsIgnoreCase(riskLevel)) {
            color = Color.parseColor("#FF1744");
            duration = 850;
        } else if ("MODERATE".equalsIgnoreCase(riskLevel)) {
            color = Color.parseColor("#FFB703");
            duration = 1250;
        } else {
            color = ContextCompat.getColor(getContext(), R.color.cyan_accent);
            duration = ripVelocity > 0.5 ? 1500 : 1900;
        }
        ringPaint.setColor(color);
        centerPaint.setColor(color);
        if (animator == null || animator.getDuration() != duration) {
            startAnimator(duration);
        } else {
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        maxRadius = Math.min(cx, cy) * 0.9f;

        // Draw inner dot
        canvas.drawCircle(cx, cy, 7f, centerPaint);

        // Draw multiple expanding rings
        for (int i = 0; i < 3; i++) {
            float phase = (pulseRadius + i * 0.33f) % 1.0f;
            float r = phase * maxRadius;
            int alpha = (int) ((1.0f - phase) * 210);
            ringPaint.setAlpha(alpha);
            canvas.drawCircle(cx, cy, r, ringPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }
}
