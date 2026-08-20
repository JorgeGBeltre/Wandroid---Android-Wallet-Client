package com.wallet.wandroid.ui.common;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.wallet.wandroid.R;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom Tab / Segmented Control with a fluid "liquid melting" indicator.
 * When toggling between tabs, the pill stretches and morphs with liquid surface tension
 * using the app's dark & emerald green color palette.
 */
public class LiquidSegmentedControl extends View {

    public interface OnTabSelectedListener {
        void onTabSelected(int index, String title);
    }

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF bgRect = new RectF();
    private final RectF indicatorRect = new RectF();

    private final List<String> tabs = new ArrayList<>();
    private int selectedIndex = 0;
    private float currentIndicatorLeft = 0f;
    private float currentIndicatorRight = 0f;
    private float targetIndicatorLeft = 0f;
    private float targetIndicatorRight = 0f;

    private int surfaceColor;
    private int surfaceCardOutline;
    private int accentColor;
    private int accentDarkColor;
    private int accentGlowColor;
    private int textPrimaryColor;
    private int textSecondaryColor;

    private OnTabSelectedListener listener;
    private ValueAnimator animator;

    public LiquidSegmentedControl(Context context) {
        super(context);
        init(context);
    }

    public LiquidSegmentedControl(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public LiquidSegmentedControl(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        surfaceColor = ContextCompat.getColor(context, R.color.surface);
        surfaceCardOutline = ContextCompat.getColor(context, R.color.divider);
        accentColor = ContextCompat.getColor(context, R.color.accent);
        accentDarkColor = ContextCompat.getColor(context, R.color.accentDark);
        accentGlowColor = ContextCompat.getColor(context, R.color.accentGlow);
        textPrimaryColor = ContextCompat.getColor(context, R.color.textPrimary);
        textSecondaryColor = ContextCompat.getColor(context, R.color.textSecondary);

        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(surfaceColor);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(context.getResources().getDisplayMetrics().density * 1f);
        borderPaint.setColor(surfaceCardOutline);

        indicatorPaint.setStyle(Paint.Style.FILL);
        glowPaint.setStyle(Paint.Style.FILL);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(14f * context.getResources().getDisplayMetrics().scaledDensity);
        textPaint.setFakeBoldText(true);

        // Default tabs
        tabs.add("Comprar Cripto");
        tabs.add("Vender Cripto");
    }

    public void setTabs(List<String> newTabs) {
        tabs.clear();
        if (newTabs != null) {
            tabs.addAll(newTabs);
        }
        selectedIndex = Math.min(selectedIndex, Math.max(0, tabs.size() - 1));
        requestLayout();
        invalidate();
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setSelectedIndex(int index) {
        if (index < 0 || index >= tabs.size() || index == selectedIndex) return;
        selectedIndex = index;
        animateIndicatorToTab(index);
        if (listener != null) {
            listener.onTabSelected(index, tabs.get(index));
        }
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bgRect.set(0, 0, w, h);

        LinearGradient gradient = new LinearGradient(
                0, 0, w, 0,
                accentColor, accentDarkColor,
                Shader.TileMode.CLAMP
        );
        indicatorPaint.setShader(gradient);

        if (!tabs.isEmpty()) {
            float tabWidth = (float) w / tabs.size();
            float padding = 4f * getResources().getDisplayMetrics().density;
            currentIndicatorLeft = selectedIndex * tabWidth + padding;
            currentIndicatorRight = (selectedIndex + 1) * tabWidth - padding;
            targetIndicatorLeft = currentIndicatorLeft;
            targetIndicatorRight = currentIndicatorRight;
        }
    }

    private void animateIndicatorToTab(int targetIndex) {
        if (tabs.isEmpty() || getWidth() <= 0) return;

        float tabWidth = (float) getWidth() / tabs.size();
        float padding = 4f * getResources().getDisplayMetrics().density;

        final float startLeft = currentIndicatorLeft;
        final float startRight = currentIndicatorRight;
        targetIndicatorLeft = targetIndex * tabWidth + padding;
        targetIndicatorRight = (targetIndex + 1) * tabWidth - padding;

        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }

        // Asymmetric spring interpolation for liquid stretch & snap
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(380);
        animator.setInterpolator(new OvershootInterpolator(1.18f));
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();

            // Liquid stretch: leading edge moves faster than trailing edge
            boolean movingRight = targetIndicatorLeft > startLeft;
            if (movingRight) {
                float rightProgress = Math.min(1f, fraction * 1.25f);
                float leftProgress = Math.max(0f, (fraction - 0.15f) / 0.85f);
                currentIndicatorRight = startRight + (targetIndicatorRight - startRight) * rightProgress;
                currentIndicatorLeft = startLeft + (targetIndicatorLeft - startLeft) * leftProgress;
            } else {
                float leftProgress = Math.min(1f, fraction * 1.25f);
                float rightProgress = Math.max(0f, (fraction - 0.15f) / 0.85f);
                currentIndicatorLeft = startLeft + (targetIndicatorLeft - startLeft) * leftProgress;
                currentIndicatorRight = startRight + (targetIndicatorRight - startRight) * rightProgress;
            }

            invalidate();
        });
        animator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            int tabCount = tabs.size();
            if (tabCount > 0) {
                float tabWidth = (float) getWidth() / tabCount;
                int clickedIndex = (int) (x / tabWidth);
                if (clickedIndex >= 0 && clickedIndex < tabCount && clickedIndex != selectedIndex) {
                    setSelectedIndex(clickedIndex);
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0 || tabs.isEmpty()) return;

        float density = getResources().getDisplayMetrics().density;
        float outerCornerRadius = 14f * density;
        float innerCornerRadius = 10f * density;
        float padding = 4f * density;

        // 1. Draw outer background
        canvas.drawRoundRect(bgRect, outerCornerRadius, outerCornerRadius, bgPaint);
        canvas.drawRoundRect(bgRect, outerCornerRadius, outerCornerRadius, borderPaint);

        // 2. Draw liquid indicator pill
        indicatorRect.set(
                currentIndicatorLeft,
                padding,
                currentIndicatorRight,
                height - padding
        );
        canvas.drawRoundRect(indicatorRect, innerCornerRadius, innerCornerRadius, indicatorPaint);

        // 3. Draw tab titles
        float tabWidth = (float) width / tabs.size();
        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        float baseline = (height - fontMetrics.bottom - fontMetrics.top) / 2f;

        for (int i = 0; i < tabs.size(); i++) {
            float tabCenterX = i * tabWidth + tabWidth / 2f;
            boolean isSelected = (i == selectedIndex);

            textPaint.setColor(isSelected ? textPrimaryColor : textSecondaryColor);
            canvas.drawText(tabs.get(i), tabCenterX, baseline, textPaint);
        }
    }
}
