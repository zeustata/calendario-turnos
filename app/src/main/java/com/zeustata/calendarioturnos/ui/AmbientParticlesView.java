package com.zeustata.calendarioturnos.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Capa atmosférica ligera de partículas flotantes (estilo MeteoAstur Lode).
 * Se pausa automáticamente en onPause() para consumo mínimo de batería.
 */
public final class AmbientParticlesView extends View {

    private static final int PARTICLE_COUNT = 26;

    private static final class Particle {
        float x;
        float y;
        float radius;
        float speedY;
        float driftX;
        float phase;
        float baseAlpha;
    }

    private final Particle[] particles = new Particle[PARTICLE_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private int tintColor = Color.parseColor("#7DD3FC");
    private boolean running = false;
    private long lastFrameMs = 0L;

    public AmbientParticlesView(Context context) {
        super(context);
        init();
    }

    public AmbientParticlesView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Particle p = new Particle();
            p.x = random.nextFloat();
            p.y = random.nextFloat();
            p.radius = 1.6f + random.nextFloat() * 3.4f;
            p.speedY = 0.006f + random.nextFloat() * 0.014f;
            p.driftX = (random.nextFloat() - 0.5f) * 0.008f;
            p.phase = random.nextFloat() * (float) (Math.PI * 2.0);
            p.baseAlpha = 0.16f + random.nextFloat() * 0.34f;
            particles[i] = p;
        }
    }

    public void setTintColor(int color) {
        this.tintColor = color;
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
        float dt = Math.min(0.05f, Math.max(0.008f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;
        float density = getResources().getDisplayMetrics().density;

        int r = Color.red(tintColor);
        int g = Color.green(tintColor);
        int b = Color.blue(tintColor);

        for (Particle p : particles) {
            if (running) {
                p.y -= p.speedY * dt;
                p.x += p.driftX * dt + (float) Math.sin(p.phase + now * 0.0006) * 0.002f * dt;
                if (p.y < -0.05f) {
                    p.y = 1.05f;
                    p.x = random.nextFloat();
                }
                if (p.x < -0.05f) p.x = 1.05f;
                if (p.x > 1.05f) p.x = -0.05f;
            }
            float twinkle = 0.65f + 0.35f * (float) Math.sin(p.phase + now * 0.0018);
            int alpha = Math.max(12, Math.min(200, Math.round(p.baseAlpha * twinkle * 255f)));
            paint.setColor(Color.argb(alpha, r, g, b));
            canvas.drawCircle(p.x * w, p.y * h, p.radius * density, paint);
        }

        if (running) {
            postInvalidateOnAnimation();
        }
    }
}
