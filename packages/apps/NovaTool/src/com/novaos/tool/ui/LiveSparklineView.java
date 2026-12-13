package com.novaos.tool.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class LiveSparklineView extends View {
    private static final int MAX_SAMPLES = 28;
    private final float[] samples = new float[MAX_SAMPLES];
    private int count = 0;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private int strokeColor = 0xFF22C55E;

    public LiveSparklineView(Context context) {
        super(context);
        init();
    }

    public LiveSparklineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LiveSparklineView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(strokeColor);

        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);
        gridPaint.setColor(0x2294A3B8);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(strokeColor);
    }

    public void setAccentColor(int color) {
        strokeColor = color;
        linePaint.setColor(color);
        dotPaint.setColor(color);
        updateGradient(getHeight());
        invalidate();
    }

    public void pushSample(float normalizedValue) {
        float clamped = Math.max(0.02f, Math.min(1.0f, normalizedValue));
        if (count < MAX_SAMPLES) {
            samples[count++] = clamped;
        } else {
            System.arraycopy(samples, 1, samples, 0, MAX_SAMPLES - 1);
            samples[MAX_SAMPLES - 1] = clamped;
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGradient(h);
    }

    private void updateGradient(int height) {
        int h = Math.max(1, height);
        int topAlpha = (strokeColor & 0x00FFFFFF) | 0x44000000;
        int bottomAlpha = (strokeColor & 0x00FFFFFF) | 0x05000000;
        fillPaint.setShader(new LinearGradient(
                0f, 0f, 0f, h,
                topAlpha, bottomAlpha,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }

        float padY = h * 0.12f;
        float usableH = h - padY * 2f;

        // Subtle horizontal reference grid (25%, 50%, 75%)
        canvas.drawLine(0f, h * 0.25f, w, h * 0.25f, gridPaint);
        canvas.drawLine(0f, h * 0.50f, w, h * 0.50f, gridPaint);
        canvas.drawLine(0f, h * 0.75f, w, h * 0.75f, gridPaint);

        if (count < 2) {
            return;
        }

        linePath.reset();
        fillPath.reset();

        float stepX = w / (float) (MAX_SAMPLES - 1);
        float startX = w - (count - 1) * stepX;

        float lastX = startX;
        float lastY = h - padY - samples[0] * usableH;

        linePath.moveTo(lastX, lastY);
        fillPath.moveTo(lastX, h);
        fillPath.lineTo(lastX, lastY);

        for (int i = 1; i < count; i++) {
            float x = startX + i * stepX;
            float y = h - padY - samples[i] * usableH;
            float midX = (lastX + x) * 0.5f;
            linePath.cubicTo(midX, lastY, midX, y, x, y);
            fillPath.cubicTo(midX, lastY, midX, y, x, y);
            lastX = x;
            lastY = y;
        }

        fillPath.lineTo(lastX, h);
        fillPath.close();

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        float radius = 3.2f * getResources().getDisplayMetrics().density;
        canvas.drawCircle(lastX, lastY, radius, dotPaint);
    }
}
