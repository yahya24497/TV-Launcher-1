package com.myhome.tv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.view.Gravity;
import android.widget.*;

/** Full-screen wallpaper slideshow with time, date and weather. */
class Ambient extends FrameLayout {
    private final ImageView[] photos = new ImageView[2];
    private final TextView weather;
    private final LinearLayout info;
    private final Handler handler = new Handler();
    private int index, front;
    private final Runnable next = new Runnable() {
        @Override
        public void run() {
            slide();
            Weather.show(getContext(), weather);
            handler.postDelayed(this, 30000);
        }
    };

    Ambient(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
        for (int i = 0; i < 2; i++) {
            photos[i] = new ImageView(c);
            photos[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
            addView(photos[i], -1, -1);
        }
        float dp = getResources().getDisplayMetrics().density;
        info = new LinearLayout(c);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding((int) (48 * dp), (int) (60 * dp), 0, (int) (36 * dp));
        info.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0xAA000000, 0}));
        String time = c.getSharedPreferences("home", Context.MODE_PRIVATE)
                .getBoolean("h24", false) ? "HH:mm" : "h:mm";
        TextClock clock = clock(time, 82);
        clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        info.addView(clock);
        info.addView(clock("EEEE, d MMMM", 20));
        weather = new TextView(c);
        weather.setTextSize(22);
        weather.setTextColor(Color.WHITE);
        info.addView(weather);
        TextView credit = new TextView(c);
        credit.setText("Weather: Open-Meteo.com");
        credit.setTextSize(10);
        credit.setTextColor(0x88FFFFFF);
        info.addView(credit);
        addView(info, new LayoutParams(-1, -2, Gravity.BOTTOM));
    }

    private TextClock clock(String format, int size) {
        TextClock t = new TextClock(getContext());
        t.setFormat12Hour(format);
        t.setFormat24Hour(format);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private void slide() {
        int count = 0;
        while (getResources().getIdentifier("photo" + (count + 1), "drawable",
                getContext().getPackageName()) != 0) count++;
        ImageView old = photos[front];
        front = 1 - front;
        ImageView fresh = photos[front];
        fresh.setImageBitmap(Glass.wallpaper(getContext(), index++ % Math.max(1, count), 1920, 1080));
        fresh.bringToFront();
        info.bringToFront();
        fresh.setAlpha(0f);
        fresh.animate().alpha(1f).setDuration(2000).withEndAction(() -> {
            if (old != photos[front]) old.setImageBitmap(null);
        });
    }

    void start() {
        stop();
        next.run();
    }

    void stop() {
        handler.removeCallbacks(next);
        for (ImageView p : photos) {
            p.animate().cancel();
            p.setImageBitmap(null);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }
}
