package com.pmdeveloper.fuelmate;

import android.content.Context;
import android.graphics.*;
import android.view.View;

public final class FuelViews {
    private FuelViews() {}

    public static final class AuroraView extends View {
        private final Paint p1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int cBg, c1, c2, c3;
        public AuroraView(Context ctx, SatinTheme th) { super(ctx); applyTheme(th); }
        public void applyTheme(SatinTheme th) { cBg = th.surfaceBg; c1 = th.orb1; c2 = th.orb2; c3 = th.orb3; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            c.drawColor(cBg);
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            p1.setShader(new RadialGradient(w * 0.14f, h * 0.12f, w * 0.65f, c1, 0, Shader.TileMode.CLAMP));
            p2.setShader(new RadialGradient(w * 0.88f, h * 0.36f, w * 0.62f, c2, 0, Shader.TileMode.CLAMP));
            p3.setShader(new RadialGradient(w * 0.48f, h * 0.88f, w * 0.56f, c3, 0, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p1); c.drawRect(0, 0, w, h, p2); c.drawRect(0, 0, w, h, p3);
        }
    }

    public static final class ServiceProgressBar extends View {
        private float pctUsed = 0.35f;
        private int accent = 0xFFDC2626, track = 0x22000000;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        public ServiceProgressBar(Context ctx, SatinTheme th) {
            super(ctx); this.accent = th.accentStart; this.track = th.dark ? 0x26FFFFFF : 0x1A000000;
        }
        public void setRemaining(double remKm, double intervalKm) {
            pctUsed = (float) Math.max(0.05, Math.min(1.0, 1.0 - (remKm / Math.max(100.0, intervalKm))));
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            float r = h * 0.5f;
            p.setColor(track); c.drawRoundRect(0, 0, w, h, r, r, p);
            p.setColor(pctUsed > 0.85f ? accent : 0xFF16A34A);
            c.drawRoundRect(0, 0, w * pctUsed, h, r, r, p);
        }
    }
}
