package com.myhome.tv;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Our own simple symbols for common apps, drawn on a 24 x 24 grid. */
class Glyph extends Drawable {
    private final String kind;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Glyph(String kind) {
        this.kind = kind;
    }

    static Glyph forApp(String key) {
        switch (key) {
            case "com.google.android.youtube.tv": return new Glyph("camera");
            case "com.netflix.ninja": return new Glyph("reel");
            case "com.spotify.tv.android": return new Glyph("note");
            case "cable": return new Glyph("tv");
            case "com.android.vending": return new Glyph("bag");
            default: return null;
        }
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        c.save();
        c.translate(b.left, b.top);
        c.scale(b.width() / 24f, b.height() / 24f);
        p.setColor(Glass.accent);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.FILL);
        if (kind.equals("camera")) {
            c.drawRoundRect(new RectF(3, 7, 15, 17), 2, 2, p);
            Path lens = new Path();
            lens.moveTo(16, 11);
            lens.lineTo(21, 8);
            lens.lineTo(21, 16);
            lens.lineTo(16, 13);
            lens.close();
            c.drawPath(lens, p);
        } else if (kind.equals("reel")) {
            c.drawCircle(12, 7.5f, 2, p);
            c.drawCircle(12, 16.5f, 2, p);
            c.drawCircle(7.5f, 12, 2, p);
            c.drawCircle(16.5f, 12, 2, p);
            p.setStyle(Paint.Style.STROKE);
            c.drawCircle(12, 12, 9.5f, p);
        } else if (kind.equals("note")) {
            c.drawOval(new RectF(4, 15, 10, 20), p);
            c.drawOval(new RectF(14, 13, 20, 18), p);
            c.drawLine(9.2f, 17, 9.2f, 6, p);
            c.drawLine(19.2f, 15, 19.2f, 4, p);
            p.setStrokeWidth(3);
            c.drawLine(9.2f, 7, 19.2f, 5, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            if (kind.equals("tv")) {
                c.drawRoundRect(new RectF(3, 8, 21, 20), 2, 2, p);
                c.drawLine(8, 3, 12, 8, p);
                c.drawLine(16, 3, 12, 8, p);
            } else {
                c.drawRoundRect(new RectF(5, 8, 19, 20), 2, 2, p);
                c.drawArc(new RectF(9, 4, 15, 12), 180, 180, false, p);
            }
        }
        c.restore();
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
