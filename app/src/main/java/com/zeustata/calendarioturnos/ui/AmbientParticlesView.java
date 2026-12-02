package com.zeustata.calendarioturnos.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Capa atmosférica de Aurora / Nebulosa Líquida viva (estilo mesh gradient animado).
 * 3 halos luminosos que fluyen claramente por detrás de las tarjetas cristal.
 * Se pausa automáticamente en onPause() para consumo mínimo de batería.
 */
public final class AmbientParticlesView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int primaryTint = Color.parseColor("#38BDF8");
    private int secondaryTint = Color.parseColor("#818CF8");
    private boolean running = false;
    private float timeSec = 0f;
    private long lastFrameMs = 0L;

    public AmbientParticlesView(Context context) {
        super(context);
    }

    public AmbientParticlesView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public void setTintColors(int primary, int secondary) {
        this.primaryTint = primary;
        this.secondaryTint = secondary;
        invalidate();
    }

    public void start() {
        if (running) return;
        running = true;
        lastFrameMs = System.currentTimeMillis();
        postInvalidateOnAnimation();
    }

    public void stop() {
        running = false;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = System.currentTimeMillis();
        if (running) {
            float dt = Math.min(0.05f, Math.max(0.008f, (now - lastFrameMs) / 1000f));
            timeSec += dt;
        }
        lastFrameMs = now;

        float minDim = Math.min(w, h);

        // Halo 1: barrido fluido superior
        float x1 = w * (0.50f + 0.42f * (float) Math.sin(timeSec * 0.85));
        float y1 = h * (0.16f + 0.14f * (float) Math.cos(timeSec * 0.65));
        drawAuroraBlob(canvas, x1, y1, minDim * 0.72f, primaryTint, 145);

        // Halo 2: onda cruzada zona media
        float x2 = w * (0.50f + 0.44f * (float) Math.cos(timeSec * 0.72 + 1.2));
        float y2 = h * (0.48f + 0.18f * (float) Math.sin(timeSec * 0.58 + 0.7));
        drawAuroraBlob(canvas, x2, y2, minDim * 0.78f, secondaryTint, 130);

        // Halo 3: pulso inferior cruzado
        float x3 = w * (0.50f + 0.40f * (float) Math.sin(timeSec * 0.62 + 3.0));
        float y3 = h * (0.82f + 0.14f * (float) Math.cos(timeSec * 0.78 + 2.1));
        drawAuroraBlob(canvas, x3, y3, minDim * 0.68f, primaryTint, 120);

        if (running) {
            postInvalidateOnAnimation();
        }
    }

    private void drawAuroraBlob(Canvas canvas, float cx, float cy, float radius, int color, int maxAlpha) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        RadialGradient grad = new RadialGradient(
                cx, cy, Math.max(1f, radius),
                new int[]{
                        Color.argb(maxAlpha, r, g, b),
                        Color.argb((int) (maxAlpha * 0.42f), r, g, b),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        );
        paint.setShader(grad);
        canvas.drawCircle(cx, cy, radius, paint);
    }
}
