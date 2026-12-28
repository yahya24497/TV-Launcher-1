package com.myhome.tv;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** A glass highlight that flows from one item to the next, stretching as it moves. */
class Lens extends View {
    private View target;
    private final RectF now = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long until;
    private boolean placed;

    Lens(Context c) {
        super(c);
    }

    void follow(View v) {
        target = v;
        until = SystemClock.uptimeMillis() + 700;
        invalidate();
    }

    // The edge in front moves faster than the edge behind, which gives the liquid stretch
    private float ease(float from, float to, boolean leading) {
        return from + (to - from) * (leading ? 0.36f : 0.17f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (target == null || !target.isShown()) return;
        if (target.getWidth() == 0) {
            postInvalidateOnAnimation();
            return;
        }
        int[] at = new int[2], me = new int[2];
        target.getLocationOnScreen(at);
        getLocationOnScreen(me);
        float l = at[0] - me[0], t = at[1] - me[1];
        float r = l + target.getWidth() * target.getScaleX();
        float b = t + target.getHeight() * target.getScaleY();
        if (!placed) {
            now.set(l, t, r, b);
            placed = true;
        } else {
            now.left = ease(now.left, l, l < now.left);
            now.right = ease(now.right, r, r > now.right);
            now.top = ease(now.top, t, t < now.top);
            now.bottom = ease(now.bottom, b, b > now.bottom);
        }
        float dp = getResources().getDisplayMetrics().density;
        float moving = Math.abs(now.centerX() - (l + r) / 2);
        float squash = Math.min(7 * dp, moving * 0.06f);
        RectF box = new RectF(now.left - 3 * dp, now.top - 3 * dp + squash,
                now.right + 3 * dp, now.bottom + 3 * dp - squash);
        float radius = Math.min(box.height() / 2, 20 * dp);

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                new int[]{0x55FFFFFF, 0x0AFFFFFF, 0x22FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(box, radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f * dp);
        paint.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{0xFFFFFFFF, Glass.accent & 0x55FFFFFF, Glass.accent}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(box, radius, radius, paint);

        if (SystemClock.uptimeMillis() < until) postInvalidateOnAnimation();
    }
}
