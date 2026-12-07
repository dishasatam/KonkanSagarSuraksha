package com.konkan.sagarsuraksha.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.konkan.sagarsuraksha.R;

/**
 * Animated real-time wave simulation view using dual-harmonic sine curves.
 * Dynamically adjusts color and turbulence based on ocean rip current risk.
 */
public class WaveView extends View {

    private Paint wavePaint1;
    private Paint wavePaint2;
    private Path wavePath1;
    private Path wavePath2;

    private float waveShift = 0f;
    private float waveHeight = 35f;
    private float waveFrequency = 0.015f;
    private ValueAnimator animator;

    public WaveView(Context context) {
        super(context);
        init();
    }

    public WaveView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public WaveView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        wavePaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        wavePaint1.setColor(ContextCompat.getColor(getContext(), R.color.wave_secondary));
        wavePaint1.setStyle(Paint.Style.FILL);

        wavePaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        wavePaint2.setColor(ContextCompat.getColor(getContext(), R.color.wave_primary));
        wavePaint2.setStyle(Paint.Style.FILL);

        wavePath1 = new Path();
        wavePath2 = new Path();

        startAnimation();
    }

    private void startAnimation() {
        animator = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        animator.setDuration(2200);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            waveShift = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    public void setWaveTurbulence(String riskLevel) {
        if ("HIGH".equalsIgnoreCase(riskLevel)) {
            waveHeight = 55f;
            wavePaint1.setColor(ContextCompat.getColor(getContext(), R.color.wave_danger));
            wavePaint2.setColor(0x80FF1744);
            if (animator != null) animator.setDuration(1200);
        } else if ("MODERATE".equalsIgnoreCase(riskLevel)) {
            waveHeight = 40f;
            wavePaint1.setColor(ContextCompat.getColor(getContext(), R.color.wave_caution));
            wavePaint2.setColor(0x80FFB703);
            if (animator != null) animator.setDuration(1800);
        } else {
            waveHeight = 28f;
            wavePaint1.setColor(ContextCompat.getColor(getContext(), R.color.wave_calm));
            wavePaint2.setColor(0x6600E5FF);
            if (animator != null) animator.setDuration(2600);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) return;

        wavePath1.reset();
        wavePath2.reset();

        float baseHeight = height * 0.55f;

        wavePath1.moveTo(0, height);
        wavePath1.lineTo(0, baseHeight);

        wavePath2.moveTo(0, height);
        wavePath2.lineTo(0, baseHeight);

        for (int x = 0; x <= width; x += 10) {
            float y1 = (float) (baseHeight + waveHeight * Math.sin(x * waveFrequency + waveShift));
            float y2 = (float) (baseHeight + (waveHeight * 0.85f) * Math.cos(x * waveFrequency * 0.9f - waveShift));

            wavePath1.lineTo(x, y1);
            wavePath2.lineTo(x, y2);
        }

        wavePath1.lineTo(width, height);
        wavePath1.close();

        wavePath2.lineTo(width, height);
        wavePath2.close();

        canvas.drawPath(wavePath1, wavePaint1);
        canvas.drawPath(wavePath2, wavePaint2);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }
}
