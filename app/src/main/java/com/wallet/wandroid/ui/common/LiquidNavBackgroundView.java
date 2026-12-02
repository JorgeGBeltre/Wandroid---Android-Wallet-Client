package com.wallet.wandroid.ui.common;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.wallet.wandroid.R;

/**
 * Custom View that renders a fluid "melting" liquid bottom bar.
 * When the active tab moves, the socket at the top edge melts and flows
 * seamlessly using cubic Bezier curves with tangency preservation and surface tension stretch.
 */
public class LiquidNavBackgroundView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path barPath = new Path();
    private final Path glowPath = new Path();

    private float currentSocketX = 0f;
    private float targetSocketX = 0f;
    private float socketRadius = 38f; // radius in dp, scaled in onSizeChanged
    private float socketDepth = 14f;  // depth of the fluid dip/crest
    private float stretchFactor = 1f;

    private int surfaceColor;
    private int surfaceLightColor;
    private int accentColor;
    private int accentGlowColor;

    private ValueAnimator socketAnimator;

    public LiquidNavBackgroundView(Context context) {
        super(context);
        init(context);
    }

    public LiquidNavBackgroundView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public LiquidNavBackgroundView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        surfaceColor = ContextCompat.getColor(context, R.color.surface);
        surfaceLightColor = ContextCompat.getColor(context, R.color.surfaceLight);
        accentColor = ContextCompat.getColor(context, R.color.accent);
        accentGlowColor = ContextCompat.getColor(context, R.color.accentGlow);

        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(surfaceColor);

        glowPaint.setStyle(Paint.Style.FILL);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(context.getResources().getDisplayMetrics().density * 1.2f);
        borderPaint.setColor(ContextCompat.getColor(context, R.color.divider));

        float density = context.getResources().getDisplayMetrics().density;
        socketRadius = 40f * density;
        socketDepth = 14f * density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (currentSocketX == 0f && w > 0) {
            currentSocketX = w / 2f;
            targetSocketX = currentSocketX;
        }

        LinearGradient gradient = new LinearGradient(
                0, 0, 0, h,
                surfaceLightColor, surfaceColor,
                Shader.TileMode.CLAMP
        );
        barPaint.setShader(gradient);
    }

    /**
     * Moves the melting socket smoothly to the specified horizontal coordinate.
     */
    public void animateToPosition(float targetX) {
        if (socketAnimator != null && socketAnimator.isRunning()) {
            socketAnimator.cancel();
        }

        final float startX = currentSocketX;
        targetSocketX = targetX;

        socketAnimator = ValueAnimator.ofFloat(0f, 1f);
        socketAnimator.setDuration(450);
        socketAnimator.setInterpolator(new OvershootInterpolator(1.15f));
        socketAnimator.addUpdateListener(animation -> {
            float progress = (float) animation.getAnimatedValue();
            currentSocketX = startX + (targetSocketX - startX) * progress;

            // Compute liquid stretch based on movement velocity / progress
            float velocity = (float) Math.sin(progress * Math.PI);
            stretchFactor = 1f + velocity * 0.35f;

            invalidate();
        });
        socketAnimator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float top = getPaddingTop();
        float cornerRadius = 24f * getResources().getDisplayMetrics().density;

        // Build continuous fluid path with Bezier curve socket
        barPath.reset();
        barPath.moveTo(0, top + cornerRadius);
        barPath.quadTo(0, top, cornerRadius, top);

        // Fluid socket geometry
        float radius = socketRadius * stretchFactor;
        float socketLeft = Math.max(cornerRadius, currentSocketX - radius);
        float socketRight = Math.min(width - cornerRadius, currentSocketX + radius);

        // Flat segment before socket
        barPath.lineTo(socketLeft, top);

        // Liquid melting cubic bezier socket (tangency solved curve)
        float c1X = socketLeft + radius * 0.35f;
        float c1Y = top;
        float c2X = currentSocketX - radius * 0.35f;
        float c2Y = top + socketDepth;
        float midX = currentSocketX;
        float midY = top + socketDepth;

        float c3X = currentSocketX + radius * 0.35f;
        float c3Y = top + socketDepth;
        float c4X = socketRight - radius * 0.35f;
        float c4Y = top;

        barPath.cubicTo(c1X, c1Y, c2X, c2Y, midX, midY);
        barPath.cubicTo(c3X, c3Y, c4X, c4Y, socketRight, top);

        // Flat segment after socket to top-right corner
        barPath.lineTo(width - cornerRadius, top);
        barPath.quadTo(width, top, width, top + cornerRadius);

        // Bottom border
        barPath.lineTo(width, height);
        barPath.lineTo(0, height);
        barPath.close();

        // 1. Draw glowing liquid aura under active socket
        glowPaint.setShader(new RadialGradient(
                currentSocketX, top + socketDepth / 2f,
                radius * 1.5f,
                new int[]{accentGlowColor, ContextCompat.getColor(getContext(), R.color.transparent)},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(currentSocketX, top + socketDepth / 2f, radius * 1.5f, glowPaint);

        // 2. Draw solid fluid bar surface
        canvas.drawPath(barPath, barPaint);

        // 3. Draw subtle top border
        canvas.drawPath(barPath, borderPaint);
    }
}
