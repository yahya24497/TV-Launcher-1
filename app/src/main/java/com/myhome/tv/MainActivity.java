package com.myhome.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewOutlineProvider;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Environment;
import android.os.StatFs;
import android.text.TextUtils;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.ViewTreeObserver;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final String CABLE = "cable";
    private SharedPreferences prefs;
    private PackageManager pm;
    private Bitmap wall, soft;
    private int loaded = -1;
    private boolean allApps;
    private String last = "";
    private FrameLayout root;
    private View shade;
    private Lens lens;
    private final Handler handler = new Handler();
    private final Runnable dim = () -> {
        if (shade != null && prefs.getBoolean("dim", true)) {
            shade.setVisibility(View.VISIBLE);
            ((Ambient) shade).start();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("home", MODE_PRIVATE);
        pm = getPackageManager();
        saveCity(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        show();
        wake();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (shade != null) ((Ambient) shade).stop();
        handler.removeCallbacks(dim);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        saveCity(intent);
        allApps = false;
        show();
    }

    @Override
    public void onBackPressed() {
        if (allApps) {
            allApps = false;
            show();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        boolean dimmed = shade != null && shade.getVisibility() == View.VISIBLE;
        wake();
        if (dimmed) return true;
        if (!allApps && event.getAction() == KeyEvent.ACTION_DOWN) {
            List<String> favs = favourites();
            int n = event.getKeyCode() - KeyEvent.KEYCODE_1;
            if (n >= 0 && n < 9 && n < favs.size()) {
                last = favs.get(n);
                open(last);
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
                customise();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void wake() {
        if (shade != null) {
            shade.setVisibility(View.GONE);
            ((Ambient) shade).stop();
        }
        handler.removeCallbacks(dim);
        handler.postDelayed(dim, 180000);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void show() {
        int choice = prefs.getInt("wall", -1);
        if (choice < 0) choice = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Math.max(1, scenes());
        Glass.dark = prefs.getBoolean("dark", true);
        int look = choice * 2 + (Glass.dark ? 1 : 0);
        if (look != loaded) {
            wall = Glass.wallpaper(this, choice, 1920, 1080);
            soft = Glass.soften(wall);
            Glass.theme(soft);
            loaded = look;
        }
        root = new FrameLayout(this);
        lens = new Lens(this);
        ImageView back = new ImageView(this);
        back.setScaleType(ImageView.ScaleType.CENTER_CROP);
        back.setImageBitmap(wall);
        root.addView(back, -1, -1);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(40), dp(28), dp(40), dp(28));
        page.setClipChildren(false);
        page.setClipToPadding(false);
        root.addView(page, -1, -1);

        if (allApps) buildAll(page);
        else buildHome(page);
        page.setAlpha(0f);
        page.setTranslationY(dp(14));
        page.animate().alpha(1f).translationY(0).setDuration(260)
                .setInterpolator(new DecelerateInterpolator());
        root.addView(lens, -1, -1);

        shade = new Ambient(this);
        shade.setVisibility(View.GONE);
        root.addView(shade, -1, -1);
        setContentView(root);
    }

    private void buildHome(LinearLayout page) {
        LinearLayout top = row(Gravity.TOP);
        LinearLayout clocks = new LinearLayout(this);
        clocks.setOrientation(LinearLayout.VERTICAL);
        clocks.addView(clock(prefs.getBoolean("h24", false) ? "HH:mm" : "h:mm", 58));
        clocks.addView(clock("EEEE, d MMMM", 18));
        TextView sky = text("", 16);
        clocks.addView(sky);
        Weather.show(this, sky);
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        clocks.addView(text(String.format("%.1f GB free", fs.getAvailableBytes() / 1e9), 13));
        top.addView(clocks, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(pill("grid", () -> { allApps = true; show(); }));
        top.addView(pill("input", this::inputsMenu));
        top.addView(pill("sliders", this::customise));
        top.addView(pill("gear", () -> start(new Intent(Settings.ACTION_SETTINGS))));
        page.addView(top);
        page.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));

        boolean list = prefs.getBoolean("list", false);
        LinearLayout apps = new LinearLayout(this);
        apps.setOrientation(list ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        apps.setGravity(Gravity.CENTER_HORIZONTAL);
        apps.setClipChildren(false);
        View first = null;
        for (String key : favourites()) {
            View tile = tile(key, list);
            apps.addView(tile);
            if (first == null || key.equals(last)) first = tile;
        }
        if (list) {
            ScrollView scroll = new ScrollView(this);
            scroll.addView(apps);
            redrawOnScroll(scroll);
            page.addView(scroll, new LinearLayout.LayoutParams(dp(260), dp(320)));
        } else {
            HorizontalScrollView scroll = new HorizontalScrollView(this);
            scroll.setClipChildren(false);
            scroll.setHorizontalScrollBarEnabled(false);
            apps.setPadding(dp(14), dp(10), dp(14), dp(10));
            scroll.addView(apps);
            scroll.setBackground(new Glass(scroll, soft, 26));
            redrawOnScroll(scroll);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.gravity = Gravity.CENTER_HORIZONTAL;
            page.addView(scroll, p);
        }
        if (first != null) first.requestFocus();
    }

    private void buildAll(LinearLayout page) {
        page.addView(text("All apps  (hold OK to add to Home)", 22));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(16), dp(16), dp(16), dp(16));
        grid.setClipChildren(false);
        LinearLayout line = null;
        View first = null;
        int i = 0;
        for (String key : installed()) {
            if (i++ % 5 == 0) {
                line = row(Gravity.CENTER);
                grid.addView(line);
            }
            View tile = tile(key, false);
            line.addView(tile);
            if (first == null || key.equals(last)) first = tile;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        redrawOnScroll(scroll);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, -1));
        if (first != null) first.requestFocus();
    }

    private void redrawOnScroll(View scroll) {
        ViewTreeObserver.OnScrollChangedListener redraw = () -> redraw(scroll);
        scroll.getViewTreeObserver().addOnScrollChangedListener(redraw);
    }

    private void redraw(View v) {
        v.invalidate();
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) redraw(g.getChildAt(i));
        }
    }

    private LinearLayout row(int gravity) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(gravity);
        l.setClipChildren(false);
        return l;
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setShadowLayer(6, 0, 2, 0x99000000);
        return t;
    }

    private TextClock clock(String format, int size) {
        TextClock c = new TextClock(this);
        c.setFormat12Hour(format);
        c.setFormat24Hour(format);
        c.setTextSize(size);
        c.setTextColor(Glass.light);
        c.setShadowLayer(8, 0, 2, 0x99000000);
        return c;
    }

    private void glass(View v, TextView label, int radius) {
        Glass g = new Glass(v, soft, radius);
        v.setBackground(g);
        v.setFocusable(true);
        v.setClickable(true);
        label.setTextColor(Glass.dark ? Color.WHITE : 0xFF111111);
        label.setShadowLayer(Glass.dark ? 6 : 0, 0, 2, 0x99000000);
        v.setOnFocusChangeListener((view, has) -> {
            g.focused = has;
            if (has) lens.follow(view);
            view.animate().scaleX(has ? 1.12f : 1f).scaleY(has ? 1.12f : 1f).setDuration(280).setInterpolator(new OvershootInterpolator(2.2f));
            view.invalidate();
        });
    }

    private View pill(String kind, Runnable action) {
        ImageView button = new ImageView(this);
        button.setImageDrawable(Glyph.button(kind));
        button.setPadding(dp(11), dp(11), dp(11), dp(11));
        glass(button, new TextView(this), 23);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(46), dp(46));
        p.setMargins(dp(6), 0, dp(6), 0);
        button.setLayoutParams(p);
        return button;
    }

    private View tile(String key, boolean wide) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        box.setGravity(wide ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        ImageView icon = new ImageView(this);
        TextView label = text(name(key), 12);
        label.setSingleLine();
        label.setGravity(Gravity.CENTER);
        boolean themed = prefs.getBoolean("themed", true);
        Drawable art = wide || themed ? null : banner(key);
        if (art != null) {
            icon.setImageDrawable(art);
            icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(icon, -1, -1);
        } else {
            box.setPadding(dp(8), dp(6), dp(8), dp(6));
            Drawable glyph = themed ? Glyph.forApp(key) : null;
            icon.setImageDrawable(glyph != null ? glyph : icon(key));
            if (themed) {
                if (glyph == null) icon.setColorFilter(Glass.iconFilter());
                GradientDrawable badge = new GradientDrawable();
                badge.setShape(GradientDrawable.OVAL);
                badge.setColor((Glass.accent & 0x00FFFFFF) | 0x2E000000);
                icon.setBackground(badge);
                icon.setPadding(dp(8), dp(8), dp(8), dp(8));
            }
            box.addView(icon, dp(wide ? 40 : 48), dp(wide ? 40 : 48));
            label.setPadding(dp(wide ? 14 : 0), dp(wide ? 0 : 4), 0, 0);
            box.addView(label, -2, -2);
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                dp(wide ? 230 : 144), dp(wide ? 54 : 81));
        p.setMargins(dp(6), dp(7), dp(6), dp(7));
        box.setLayoutParams(p);
        glass(box, label, 16);
        box.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(16));
            }
        });
        box.setClipToOutline(true);
        box.setOnClickListener(v -> { last = key; open(key); });
        box.setOnLongClickListener(v -> { last = key; edit(key); return true; });
        return box;
    }

    private Drawable icon(String key) {
        try {
            if (!key.equals(CABLE)) return pm.getApplicationIcon(key);
        } catch (PackageManager.NameNotFoundException ignored) { }
        return getResources().getDrawable(android.R.drawable.ic_menu_slideshow);
    }

    private Intent launchIntent(String p) {
        Intent i = pm.getLeanbackLaunchIntentForPackage(p);
        return i != null ? i : pm.getLaunchIntentForPackage(p);
    }

    private boolean isInstalled(String p) {
        try {
            pm.getApplicationInfo(p, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private Drawable banner(String key) {
        if (key.equals(CABLE)) return null;
        try {
            Intent i = launchIntent(key);
            Drawable b = i == null ? null : pm.getActivityBanner(i);
            return b != null ? b : pm.getApplicationBanner(key);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private String name(String key) {
        if (key.equals(CABLE)) return "Cable TV";
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(key, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return key;
        }
    }

    private List<String> favourites() {
        String saved = prefs.getString("favs", "com.google.android.youtube.tv,"
                + "com.netflix.ninja,com.spotify.tv.android," + CABLE);
        List<String> out = new ArrayList<>();
        for (String s : saved.split(",")) if (s.equals(CABLE) || isInstalled(s)) out.add(s);
        return out;
    }

    private void save(List<String> favs) {
        prefs.edit().putString("favs", TextUtils.join(",", favs)).apply();
        show();
    }

    private List<String> installed() {
        Map<String, String> found = new HashMap<>();
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                String p = r.activityInfo.packageName;
                if (!p.equals(getPackageName())) found.put(p, name(p));
            }
        }
        List<String> out = new ArrayList<>(found.keySet());
        Collections.sort(out, (a, b) -> found.get(a).compareToIgnoreCase(found.get(b)));
        out.add(0, CABLE);
        return out;
    }

    private void start(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, "Could not open that", Toast.LENGTH_LONG).show();
        }
    }

    private void open(String key) {
        if (key.equals(CABLE)) {
            openCable();
            return;
        }
        Intent i = launchIntent(key);
        if (i == null) Toast.makeText(this, "App not installed", Toast.LENGTH_LONG).show();
        else start(i);
    }

    private List<TvInputInfo> inputs() {
        TvInputManager m = (TvInputManager) getSystemService(Context.TV_INPUT_SERVICE);
        return m == null ? new ArrayList<>() : m.getTvInputList();
    }

    private void openInput(TvInputInfo in) {
        start(new Intent(Intent.ACTION_VIEW, in.isPassthroughInput()
                ? TvContract.buildChannelUriForPassthroughInput(in.getId())
                : TvContract.buildChannelsUriForInput(in.getId())));
    }

    private void openCable() {
        String chosen = prefs.getString("cableTarget", "");
        if (chosen.startsWith("app:")) {
            open(chosen.substring(4));
            return;
        }
        for (TvInputInfo in : inputs()) {
            boolean match = chosen.isEmpty()
                    ? in.getType() == TvInputInfo.TYPE_TUNER : in.getId().equals(chosen);
            if (match) {
                openInput(in);
                return;
            }
        }
        chooseCable();
    }

    private void menu(String title, List<String> names, List<Runnable> actions) {
        new AlertDialog.Builder(this, Glass.dark
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(title)
                .setItems(names.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    private void inputsMenu() {
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        for (TvInputInfo in : inputs()) {
            names.add(String.valueOf(in.loadLabel(this)));
            actions.add(() -> openInput(in));
        }
        menu("Inputs", names, actions);
    }

    private void chooseCable() {
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        for (TvInputInfo in : inputs()) {
            names.add("Input: " + in.loadLabel(this));
            actions.add(() -> setCable(in.getId()));
        }
        for (String p : installed()) {
            if (p.equals(CABLE)) continue;
            names.add("App: " + name(p));
            actions.add(() -> setCable("app:" + p));
        }
        menu("What should Cable TV open?", names, actions);
    }

    private void setCable(String target) {
        prefs.edit().putString("cableTarget", target).apply();
        openCable();
    }

    private void edit(String key) {
        List<String> favs = favourites();
        int at = favs.indexOf(key);
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (at < 0) {
            names.add("Add to Home");
            actions.add(() -> {
                if (favs.size() >= 9) {
                    Toast.makeText(this, "Home is full (9)", Toast.LENGTH_LONG).show();
                } else {
                    favs.add(key);
                    save(favs);
                }
            });
        } else {
            names.add("Move earlier");
            actions.add(() -> { if (at > 0) Collections.swap(favs, at, at - 1); save(favs); });
            names.add("Move later");
            actions.add(() -> { if (at < favs.size() - 1) Collections.swap(favs, at, at + 1); save(favs); });
            names.add("Remove from Home");
            actions.add(() -> { favs.remove(at); save(favs); });
        }
        if (key.equals(CABLE)) {
            names.add("Choose what Cable TV opens");
            actions.add(this::chooseCable);
        }
        if (!key.equals(CABLE)) {
            names.add("App info (uninstall, clear cache)");
            actions.add(() -> start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + key))));
        }
        menu(name(key), names, actions);
    }

    private void customise() {
        menu("Customise",
                Arrays.asList("Wallpaper", "Dark or light theme", "Themed or original icons",
                        "Dock or List", "12 or 24 hour", "Idle screen on or off", "Weather city"),
                Arrays.asList(this::wallpaperMenu, () -> flip("dark", true),
                        () -> flip("themed", true), () -> flip("list", false),
                        () -> flip("h24", false), () -> flip("dim", true), this::cityDialog));
    }

    private int scenes() {
        int n = 0;
        while (getResources().getIdentifier("photo" + (n + 1), "drawable", getPackageName()) != 0) n++;
        return n;
    }

    private void setCity(String city) {
        prefs.edit().putString("city", city).remove("weather").remove("weatherAt").apply();
    }

    private void saveCity(Intent intent) {
        String city = intent.getStringExtra("city");
        if (city != null) setCity(city);
    }

    private void cityDialog() {
        EditText box = new EditText(this);
        box.setSingleLine();
        box.setText(prefs.getString("city", ""));
        new AlertDialog.Builder(this)
                .setTitle("Weather city")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    setCity(box.getText().toString().trim());
                    show();
                })
                .show();
    }

    private void wallpaperMenu() {
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        int count = scenes();
        for (int i = 0; i <= count; i++) {
            final int n = i < count ? i : -1;
            names.add(n < 0 ? "New scene every day" : "Scene " + (i + 1));
            actions.add(() -> { prefs.edit().putInt("wall", n).apply(); show(); });
        }
        menu("Wallpaper", names, actions);
    }

    private void flip(String key, boolean fallback) {
        prefs.edit().putBoolean(key, !prefs.getBoolean(key, fallback)).apply();
        show();
    }
}
