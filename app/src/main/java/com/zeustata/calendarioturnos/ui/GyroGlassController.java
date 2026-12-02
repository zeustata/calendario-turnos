package com.zeustata.calendarioturnos.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Efecto Liquid Glass reactivo al movimiento del móvil (inspirado en gyroGlass.js de MeteoAstur Lode).
 * Aplica un brillo especular y matiz cromático dinámico sobre el foreground de botones y tarjetas
 * sin alterar su fondo ni sus colores base.
 */
public final class GyroGlassController implements SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor tiltSensor;
    private final List<GyroOverlayDrawable> overlays = new ArrayList<>();

    private float currentX = 0.5f;
    private float currentY = 0.35f;
    private float targetX = 0.5f;
    private float targetY = 0.35f;

    public GyroGlassController(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            Sensor gravity = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
            tiltSensor = (gravity != null) ? gravity : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        } else {
            tiltSensor = null;
        }
    }

    public void attach(View view, float cornerRadiusDp, float intensity) {
        if (view == null) return;
        float d = view.getResources().getDisplayMetrics().density;
        GyroOverlayDrawable overlay = new GyroOverlayDrawable(cornerRadiusDp * d, intensity);
        view.setForeground(overlay);
        overlays.add(overlay);
    }

    public void onResume() {
        if (sensorManager != null && tiltSensor != null) {
            sensorManager.registerListener(this, tiltSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    public void onPause() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length < 3) return;
        // x: inclinación lateral (-9.8 a +9.8), y: inclinación vertical
        float ax = clamp(event.values[0] / 6.5f, -1f, 1f);
        float ay = clamp((event.values[1] - 4.5f) / 6.5f, -1f, 1f);

        targetX = clamp(0.5f - ax * 0.45f, 0.05f, 0.95f);
        targetY = clamp(0.5f + ay * 0.45f, 0.05f, 0.95f);

        currentX += (targetX - currentX) * 0.16f;
        currentY += (targetY - currentY) * 0.16f;

        for (GyroOverlayDrawable overlay : overlays) {
            overlay.updateLight(currentX, currentY);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No requerido
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static final class GyroOverlayDrawable extends Drawable {
        private final float cornerRadiusPx;
        private final float intensity;
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF rectF = new RectF();
        private float lx = 0.5f;
        private float ly = 0.35f;

        GyroOverlayDrawable(float cornerRadiusPx, float intensity) {
            this.cornerRadiusPx = cornerRadiusPx;
            this.intensity = intensity;
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(2.4f);
        }

        void updateLight(float x, float y) {
            this.lx = x;
            this.ly = y;
            invalidateSelf();
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;

            float w = b.width();
            float h = b.height();
            float r = Math.min(cornerRadiusPx, Math.min(w, h) / 2f);
            rectF.set(b);
            clipPath.reset();
            clipPath.addRoundRect(rectF, r, r, Path.Direction.CW);

            int save = canvas.save();
            canvas.clipPath(clipPath);

            // Matiz cromático dinámico según inclinación (cielo ↔ perla ↔ violeta suave)
            int tintColor = interpolateTint(lx);
            int centerAlpha = Math.round(78 * intensity);
            int midAlpha = Math.round(34 * intensity);

            float cx = b.left + w * lx;
            float cy = b.top + h * ly;
            float radius = Math.max(w, h) * 0.85f;

            RadialGradient radial = new RadialGradient(
                    cx, cy, Math.max(1f, radius),
                    new int[]{
                            Color.argb(centerAlpha, 255, 255, 255),
                            Color.argb(midAlpha, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor)),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP
            );
            glowPaint.setShader(radial);
            canvas.drawRect(rectF, glowPaint);

            // Borde especular direccional
            int rimAlpha = Math.round(95 * intensity);
            LinearGradient rimGrad = new LinearGradient(
                    cx - w * 0.5f, cy - h * 0.5f,
                    cx + w * 0.5f, cy + h * 0.5f,
                    new int[]{
                            Color.argb(rimAlpha, 255, 255, 255),
                            Color.argb(Math.round(40 * intensity), Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor)),
                            Color.TRANSPARENT
                    },
                    null,
                    Shader.TileMode.CLAMP
            );
            rimPaint.setShader(rimGrad);
            canvas.drawRoundRect(rectF, r, r, rimPaint);

            canvas.restoreToCount(save);
        }

        private static int interpolateTint(float t) {
            // 0.0 -> cielo (#38BDF8), 0.5 -> turquesa suave (#67E8F9), 1.0 -> lavanda (#C084FC)
            int r1 = 56, g1 = 189, b1 = 248;
            int r2 = 192, g2 = 132, b2 = 252;
            int r = Math.round(r1 + (r2 - r1) * t);
            int g = Math.round(g1 + (g2 - g1) * t);
            int b = Math.round(b1 + (b2 - b1) * t);
            return Color.rgb(r, g, b);
        }

        @Override
        public void setAlpha(int alpha) {
            glowPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            glowPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
