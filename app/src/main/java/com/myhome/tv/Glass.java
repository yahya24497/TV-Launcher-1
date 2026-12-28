package com.myhome.tv;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Frosted glass: a blurred slice of the wallpaper, a tint, a sheen and a bright rim. */
class Glass extends Drawable {
    boolean focused;
    static int accent = 0xFFFFFFFF, light = 0xFFFFFFFF;
    static boolean dark = true;
    private final View view;
    private final Bitmap soft;
    private final float radius, dp;
    private final int width, height;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    Glass(View view, Bitmap soft, int radiusDp) {
        this.view = view;
        this.soft = soft;
        dp = view.getResources().getDisplayMetrics().density;
        radius = radiusDp * dp;
        width = view.getResources().getDisplayMetrics().widthPixels;
        height = view.getResources().getDisplayMetrics().heightPixels;
    }

    @Override
    public void draw(Canvas canvas) {
        RectF r = new RectF(getBounds());
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        BitmapShader shader = new BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        // Slightly magnified, like a lens
        m.setScale(width * 1.14f / soft.getWidth(), height * 1.14f / soft.getHeight());
        m.postTranslate(-at[0] - width * 0.07f, -at[1] - height * 0.07f);
        shader.setLocalMatrix(m);
        fill(canvas, r, shader);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dark ? (focused ? 0x55FFFFFF : 0x18000000)
                : (focused ? 0xAAFFFFFF : 0x55FFFFFF));
        canvas.drawRoundRect(r, radius, radius, paint);
        fill(canvas, r, new LinearGradient(0, r.top, 0, r.top + r.height() / 2,
                0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        r.inset(dp * 0.75f, dp * 0.75f);
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp * 1.5f);
        paint.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{0x99FFFFFF, 0x10FFFFFF, 0x55FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(r, radius, radius, paint);
    }

    private void fill(Canvas canvas, RectF r, Shader shader) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setShader(shader);
        canvas.drawRoundRect(r, radius, radius, paint);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    static Bitmap wallpaper(Context c, int choice, int w, int h) {
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        int id = c.getResources().getIdentifier(
                "photo" + (choice + 1), "drawable", c.getPackageName());
        Bitmap photo = id == 0 ? null : BitmapFactory.decodeResource(c.getResources(), id);
        if (photo != null) {
            float s = Math.max(w / (float) photo.getWidth(), h / (float) photo.getHeight());
            Matrix m = new Matrix();
            m.setScale(s, s);
            m.postTranslate((w - photo.getWidth() * s) / 2, (h - photo.getHeight() * s) / 2);
            canvas.drawBitmap(photo, m, paint);
        } else {
            int[] colors = choice == 7
                    ? new int[]{0xFF02040F, 0xFF101B44, 0xFF2B3A6B}
                    : new int[]{0xFF0E2433, 0xFF4C6078, 0xFFC9957F};
            paint.setShader(new LinearGradient(0, 0, 0, h, colors, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
        }
        if (dark) canvas.drawColor(0x33000000);
        // Darken the top a little so the clock stays readable
        paint.setShader(new LinearGradient(0, 0, 0, h * 0.4f, 0x66000000, 0, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h * 0.4f, paint);
        return out;
    }

    // Picks the colours for icons, focus ring and clock from the wallpaper
    static void theme(Bitmap b) {
        float[] hsv = new float[3];
        double x = 0, y = 0;
        for (int i = 0; i < b.getWidth(); i += 4) {
            for (int j = 0; j < b.getHeight(); j += 4) {
                Color.colorToHSV(b.getPixel(i, j), hsv);
                double weight = hsv[1] * hsv[2];
                x += weight * Math.cos(Math.toRadians(hsv[0]));
                y += weight * Math.sin(Math.toRadians(hsv[0]));
            }
        }
        float hue = (float) ((Math.toDegrees(Math.atan2(y, x)) + 360) % 360);
        accent = Color.HSVToColor(new float[]{hue, dark ? 0.35f : 0.75f, dark ? 1f : 0.45f});
        light = Color.HSVToColor(new float[]{hue, 0.15f, 1f});
    }

    static ColorMatrixColorFilter iconFilter() {
        float[] m = new float[20];
        int[] c = {Color.red(accent), Color.green(accent), Color.blue(accent)};
        for (int row = 0; row < 3; row++) {
            float k = c[row] / 255f * 0.75f;
            m[row * 5] = k * 0.213f;
            m[row * 5 + 1] = k * 0.715f;
            m[row * 5 + 2] = k * 0.072f;
            m[row * 5 + 4] = c[row] * 0.35f;
        }
        m[18] = 1;
        return new ColorMatrixColorFilter(m);
    }

    static Bitmap soften(Bitmap source) {
        int w = 320, h = 180;
        Bitmap small = Bitmap.createScaledBitmap(source, w, h, true)
                .copy(Bitmap.Config.ARGB_8888, true);
        int[] px = new int[w * h];
        small.getPixels(px, 0, w, 0, 0, w, h);
        for (int pass = 0; pass < 2; pass++) {
            int step = pass % 2 == 0 ? 1 : w;
            int[] in = px.clone();
            for (int i = 0; i < in.length; i++) {
                int r = 0, g = 0, b = 0;
                for (int k = -3; k <= 3; k++) {
                    int p = in[Math.max(0, Math.min(in.length - 1, i + k * step))];
                    r += Color.red(p);
                    g += Color.green(p);
                    b += Color.blue(p);
                }
                px[i] = Color.rgb(r / 7, g / 7, b / 7);
            }
        }
        small.setPixels(px, 0, w, 0, 0, w, h);
        return small;
    }
}
