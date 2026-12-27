package com.myhome.tv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    // Name shown on screen, then the app's package name
    private static final String[][] APPS = {
        {"YouTube", "com.google.android.youtube.tv"},
        {"Netflix", "com.netflix.ninja"},
        {"Spotify", "com.spotify.tv.android"},
        {"Cable TV", "com.tcl.tv"},
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);

        // Uses res/drawable/wallpaper.jpg if you add one, otherwise a dusk gradient
        int photo = getResources().getIdentifier("wallpaper", "drawable", getPackageName());
        if (photo != 0) {
            ImageView image = new ImageView(this);
            image.setImageResource(photo);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            root.addView(image);
        } else {
            root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF0E2433, 0xFF4C6078, 0xFFC9957F}));
        }

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("H:mm");
        clock.setTextSize(64);
        clock.setTextColor(Color.WHITE);
        clock.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        clock.setShadowLayer(8, 0, 2, 0x88000000);
        root.addView(clock, place(-2, -2, Gravity.TOP | Gravity.START, 48, 32));

        root.addView(tile("Settings", new Intent(Settings.ACTION_SETTINGS)),
                place(dp(120), dp(44), Gravity.TOP | Gravity.END, 48, 40));

        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setClipChildren(false);
        for (String[] app : APPS) {
            Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(app[1]);
            if (launch == null) launch = getPackageManager().getLaunchIntentForPackage(app[1]);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(170), dp(80));
            size.setMargins(dp(10), 0, dp(10), 0);
            dock.addView(tile(app[0], launch), size);
        }
        root.setClipChildren(false);
        root.addView(dock, place(-1, dp(120), Gravity.BOTTOM, 0, 40));

        setContentView(root);
        dock.getChildAt(0).requestFocus();
    }

    private TextView tile(String name, Intent launch) {
        TextView view = new TextView(this);
        view.setText(name);
        view.setTextSize(20);
        view.setGravity(Gravity.CENTER);
        view.setFocusable(true);
        view.setClickable(true);
        paint(view, false);
        view.setOnFocusChangeListener((v, focused) -> paint(view, focused));
        view.setOnClickListener(v -> {
            try {
                startActivity(launch);
            } catch (Exception e) {
                Toast.makeText(this, name + " could not be opened", Toast.LENGTH_SHORT).show();
            }
        });
        return view;
    }

    private void paint(TextView view, boolean focused) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(14));
        shape.setColor(focused ? Color.WHITE : 0x66000000);
        view.setBackground(shape);
        view.setTextColor(focused ? 0xFF0E2433 : Color.WHITE);
        view.setScaleX(focused ? 1.1f : 1f);
        view.setScaleY(focused ? 1.1f : 1f);
    }

    private FrameLayout.LayoutParams place(int w, int h, int gravity, int side, int edge) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, gravity);
        p.setMargins(dp(side), dp(edge), dp(side), dp(edge));
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // Home screen stays put when Back is pressed
    @Override
    public void onBackPressed() { }
}
