package com.konkan.sagarsuraksha.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

/**
 * Custom interactive educational diagram rendering rip current hydrodynamics:
 * Feeder currents, seaward rip neck, rip head, sandbars, and the parallel escape trajectory.
 */
public class RipCurrentDiagramView extends View {

    private Paint beachPaint;
    private Paint waterPaint;
    private Paint sandbarPaint;
    private Paint ripCurrentPaint;
    private Paint escapePaint;
    private Paint textPaint;

    private float animPhase = 0f;
    private ValueAnimator animator;
    private double liveRipVelocity = 0.0;
    private String liveRiskLevel = "LOW";

    public RipCurrentDiagramView(Context context) {
        super(context);
        init();
    }

    public RipCurrentDiagramView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RipCurrentDiagramView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        beachPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        beachPaint.setColor(0xFFF39C12); // Golden sand color
        beachPaint.setStyle(Paint.Style.FILL);

        waterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        waterPaint.setColor(0xFF0F3460); // Deep sea
        waterPaint.setStyle(Paint.Style.FILL);

        sandbarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sandbarPaint.setColor(0x80D4AC0D); // Submerged sandbar
        sandbarPaint.setStyle(Paint.Style.FILL);

        ripCurrentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ripCurrentPaint.setColor(0xFFFF1744); // Danger Red Rip Stream
        ripCurrentPaint.setStyle(Paint.Style.STROKE);
        ripCurrentPaint.setStrokeWidth(8f);

        escapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        escapePaint.setColor(0xFF00E676); // Safe Escape Path Green
        escapePaint.setStyle(Paint.Style.STROKE);
        escapePaint.setStrokeWidth(6f);
        escapePaint.setPathEffect(new DashPathEffect(new float[]{15f, 10f}, 0f));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(26f);
        textPaint.setFakeBoldText(true);

        animator = ValueAnimator.ofFloat(0f, 40f);
        animator.setDuration(1500);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            animPhase = (float) animation.getAnimatedValue();
            escapePaint.setPathEffect(new DashPathEffect(new float[]{15f, 10f}, animPhase));
            invalidate();
        });
        animator.start();
    }

    public void setLiveRipCondition(String riskLevel, double ripVelocity) {
        this.liveRiskLevel = riskLevel != null ? riskLevel : "LOW";
        this.liveRipVelocity = ripVelocity;
        if ("HIGH".equalsIgnoreCase(this.liveRiskLevel)) {
            ripCurrentPaint.setColor(0xFFFF1744);
            ripCurrentPaint.setStrokeWidth(11f);
            if (animator != null) animator.setDuration(900);
        } else if ("MODERATE".equalsIgnoreCase(this.liveRiskLevel)) {
            ripCurrentPaint.setColor(0xFFFFB703);
            ripCurrentPaint.setStrokeWidth(8f);
            if (animator != null) animator.setDuration(1250);
        } else {
            ripCurrentPaint.setColor(0xFF00E5FF);
            ripCurrentPaint.setStrokeWidth(6f);
            if (animator != null) animator.setDuration(1700);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        // 1. Draw Deep Ocean Background
        canvas.drawRect(0, 0, w, h, waterPaint);

        // 2. Draw Sandy Beach at Bottom
        float beachHeight = h * 0.28f;
        RectF beachRect = new RectF(0, h - beachHeight, w, h);
        canvas.drawRect(beachRect, beachPaint);

        textPaint.setColor(0xFF4A235A);
        textPaint.setTextSize(28f);
        canvas.drawText("SHORELINE / BEACH SAND (BEACH)", w * 0.22f, h - 30, textPaint);

        // 3. Draw Submerged Sandbars (Left & Right with a channel gap in the middle)
        float sandbarY = h * 0.45f;
        float sandbarH = h * 0.12f;
        canvas.drawRoundRect(new RectF(w * 0.05f, sandbarY, w * 0.38f, sandbarY + sandbarH), 12f, 12f, sandbarPaint);
        canvas.drawRoundRect(new RectF(w * 0.62f, sandbarY, w * 0.95f, sandbarY + sandbarH), 12f, 12f, sandbarPaint);

        textPaint.setColor(0xFFF9E79F);
        textPaint.setTextSize(22f);
        canvas.drawText("Sandbar (Breaking waves)", w * 0.07f, sandbarY + 35, textPaint);
        canvas.drawText("Sandbar (Breaking waves)", w * 0.64f, sandbarY + 35, textPaint);

        // 4. Draw Danger Rip Neck in the channel flowing seaward
        float midX = w / 2f;
        Path ripPath = new Path();
        ripPath.moveTo(midX, h - beachHeight - 10);
        ripPath.lineTo(midX, h * 0.15f);
        canvas.drawPath(ripPath, ripCurrentPaint);

        // Draw Rip Head (Mushroom dispersion at top)
        Path headPath = new Path();
        headPath.moveTo(midX, h * 0.18f);
        headPath.quadTo(midX - 70, h * 0.10f, midX - 90, h * 0.06f);
        headPath.moveTo(midX, h * 0.18f);
        headPath.quadTo(midX + 70, h * 0.10f, midX + 90, h * 0.06f);
        canvas.drawPath(headPath, ripCurrentPaint);

        // Danger Warning Label
        textPaint.setColor(ripCurrentPaint.getColor());
        textPaint.setTextSize(25f);
        String label = liveRipVelocity > 0
                ? String.format(java.util.Locale.US, "⚡ RIP NECK: %.1f m/s (%s)", liveRipVelocity, liveRiskLevel)
                : "⚠️ RIP NECK (Seaward channel)";
        canvas.drawText(label, midX - 180, h * 0.35f, textPaint);

        // 5. Draw Feeder Currents (flowing into rip channel)
        Path feederLeft = new Path();
        feederLeft.moveTo(w * 0.2f, h - beachHeight - 20);
        feederLeft.quadTo(midX - 40, h - beachHeight - 20, midX, h - beachHeight - 40);
        canvas.drawPath(feederLeft, ripCurrentPaint);

        Path feederRight = new Path();
        feederRight.moveTo(w * 0.8f, h - beachHeight - 20);
        feederRight.quadTo(midX + 40, h - beachHeight - 20, midX, h - beachHeight - 40);
        canvas.drawPath(feederRight, ripCurrentPaint);

        // 6. Draw SAFE ESCAPE ROUTE (Green Dash Arrow)
        Path escapeRoute = new Path();
        escapeRoute.moveTo(midX, h * 0.40f);
        escapeRoute.lineTo(w * 0.82f, h * 0.40f);
        escapeRoute.lineTo(w * 0.82f, h - beachHeight - 15);
        canvas.drawPath(escapeRoute, escapePaint);

        textPaint.setColor(0xFF00E676);
        textPaint.setTextSize(25f);
        canvas.drawText("✓ ESCAPE: SWIM PARALLEL TO SHORE", w * 0.28f, h * 0.48f, textPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }
}
