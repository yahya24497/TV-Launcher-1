package com.myhome.tv;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Scanner;
import org.json.JSONObject;

/** Current weather from the free Open-Meteo service. */
class Weather {
    static void show(Context c, TextView view) {
        SharedPreferences p = c.getSharedPreferences("home", Context.MODE_PRIVATE);
        String city = p.getString("city", "");
        if (city.isEmpty()) return;
        view.setText(p.getString("weather", ""));
        if (System.currentTimeMillis() - p.getLong("weatherAt", 0) < 1800000) return;
        new Thread(() -> {
            try {
                JSONObject place = get("https://geocoding-api.open-meteo.com/v1/search?count=1&name="
                        + URLEncoder.encode(city, "UTF-8")).getJSONArray("results").getJSONObject(0);
                JSONObject now = get("https://api.open-meteo.com/v1/forecast?latitude="
                        + place.getDouble("latitude") + "&longitude=" + place.getDouble("longitude")
                        + "&current=temperature_2m,weather_code").getJSONObject("current");
                String text = Math.round(now.getDouble("temperature_2m")) + "\u00b0C  "
                        + describe(now.getInt("weather_code")) + "  \u00b7  " + city;
                p.edit().putString("weather", text).putLong("weatherAt", System.currentTimeMillis()).apply();
                view.post(() -> view.setText(text));
            } catch (Exception ignored) {
            }
        }).start();
    }

    private static JSONObject get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try (InputStream in = c.getInputStream(); Scanner s = new Scanner(in, "UTF-8")) {
            return new JSONObject(s.useDelimiter("\\A").next());
        }
    }

    private static String describe(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Cloudy";
        if (code <= 48) return "Fog";
        if (code <= 67) return "Rain";
        if (code <= 77) return "Snow";
        if (code <= 82) return "Showers";
        if (code <= 86) return "Snow showers";
        return "Thunderstorm";
    }
}
