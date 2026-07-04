package com.wallet.wandroid.ui.cards;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Draws the card-scanning guidance overlay: a dimmed scrim over the whole camera
 * preview with a rounded, credit-card-shaped (ISO 1.586:1) window punched out in the
 * centre, plus accent corner brackets that frame where to place the card. Stateless —
 * it recomputes the window from the view size, so it stays correct on any screen.
 *
 * <p>The window rectangle is exposed via {@link #getCardWindow()} so the host can align
 * hints or the focus ring to it.
 */
public class ScannerOverlayView extends View {

    /** ISO/IEC 7810 ID-1 card aspect ratio (width : height). */
    private static final float CARD_RATIO = 1.586f;

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF window = new RectF();
    private final Path scrimPath = new Path();

    private float hMarginPx;
    private float cornerRadiusPx;
    private float cornerLenPx;

    public ScannerOverlayView(Context context) {
        super(context);
        init();
    }

    public ScannerOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ScannerOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        hMarginPx = 28f * density;
        cornerRadiusPx = 18f * density;
        cornerLenPx = 30f * density;

        // Scrim: the app background at ~74% so the card window reads as a bright cut-out.
        scrimPaint.setColor(Color.parseColor("#BD0F0C20"));
        scrimPaint.setStyle(Paint.Style.FILL);

        // Faint window edge.
        borderPaint.setColor(Color.parseColor("#33FFFFFF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f * density);

        // Accent green corner brackets (matches colors.xml `accent` #1F8A5B).
        cornerPaint.setColor(Color.parseColor("#1F8A5B"));
        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeWidth(3.5f * density);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    /** The current card window rectangle in view pixels (valid after layout). */
    public RectF getCardWindow() {
        return new RectF(window);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float w = getWidth();
        final float h = getHeight();
        if (w <= 0 || h <= 0) return;

        final float cardW = w - 2f * hMarginPx;
        final float cardH = cardW / CARD_RATIO;
        final float top = (h - cardH) / 2f;
        window.set(hMarginPx, top, hMarginPx + cardW, top + cardH);

        // Dim everything except the rounded card window (EVEN_ODD leaves the window clear).
        scrimPath.reset();
        scrimPath.addRect(0f, 0f, w, h, Path.Direction.CW);
        scrimPath.addRoundRect(window, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW);
        scrimPath.setFillType(Path.FillType.EVEN_ODD);
        canvas.drawPath(scrimPath, scrimPaint);

        canvas.drawRoundRect(window, cornerRadiusPx, cornerRadiusPx, borderPaint);
        drawCorners(canvas);
    }

    private void drawCorners(Canvas canvas) {
        final float l = window.left, t = window.top, r = window.right, b = window.bottom;
        final float len = cornerLenPx;
        // Top-left
        canvas.drawLine(l, t + len, l, t + cornerRadiusPx, cornerPaint);
        canvas.drawLine(l + cornerRadiusPx, t, l + len, t, cornerPaint);
        // Top-right
        canvas.drawLine(r - len, t, r - cornerRadiusPx, t, cornerPaint);
        canvas.drawLine(r, t + cornerRadiusPx, r, t + len, cornerPaint);
        // Bottom-right
        canvas.drawLine(r, b - len, r, b - cornerRadiusPx, cornerPaint);
        canvas.drawLine(r - cornerRadiusPx, b, r - len, b, cornerPaint);
        // Bottom-left
        canvas.drawLine(l + len, b, l + cornerRadiusPx, b, cornerPaint);
        canvas.drawLine(l, b - cornerRadiusPx, l, b - len, cornerPaint);
    }
}
