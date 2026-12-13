/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/**
 * Weather for the Titan Black face.
 *
 * The stock app used AccuWeather with the device location.  That service is
 * gone and needs Samsung's key, so this uses the free Open-Meteo API instead:
 * no key, no location permission, the city is chosen in the watch settings.
 * The data is cached for six hours exactly like the stock app did.
 */
public final class WeatherRepository {

    private static final String TAG = "CoverClockWeather";
    private static final String PREF = "com.sec.android.app.premiumwatch.weather_preferences";
    private static final long MAX_AGE_MS = 6L * 60L * 60L * 1000L;

    // Keep the stock preference keys so a data partition migrated from the
    // stock ROM still has usable values.
    public static final String KEY_SAVED = "isWeatherDataSave";
    public static final String KEY_TIME = "current_time";
    public static final String KEY_CITY = "weather_city";
    public static final String KEY_TEMP = "current_temp";
    public static final String KEY_ICON = "current_icon";
    public static final String KEY_TOMORROW_MIN = "tomorrow_temp_min";
    public static final String KEY_TOMORROW_MAX = "tomorrow_temp_max";
    public static final String KEY_TOMORROW_ICON = "tomorrow_icon";
    public static final String KEY_AFTER_MIN = "after_tomorrow_temp_min";
    public static final String KEY_AFTER_MAX = "after_tomorrow_temp_max";
    public static final String KEY_AFTER_ICON = "after_tomorrow_icon";

    /** name shown in the settings picker -> {key, latitude, longitude}. */
    private static final String[][] CITIES = {
            {"长春", "Changchun", "43.88", "125.32"},
            {"北京", "Beijing", "39.90", "116.41"},
            {"上海", "Shanghai", "31.23", "121.47"},
            {"广州", "Guangzhou", "23.13", "113.26"},
            {"深圳", "Shenzhen", "22.54", "114.06"},
            {"成都", "Chengdu", "30.57", "104.07"},
            {"武汉", "Wuhan", "30.59", "114.31"},
            {"西安", "Xi'an", "34.34", "108.94"},
            {"哈尔滨", "Harbin", "45.80", "126.53"},
            {"沈阳", "Shenyang", "41.81", "123.43"},
            {"伦敦", "London", "51.51", "-0.13"},
            {"纽约", "New York", "40.71", "-74.01"},
            {"东京", "Tokyo", "35.68", "139.69"},
            {"巴黎", "Paris", "48.86", "2.35"},
            {"悉尼", "Sydney", "-33.87", "151.21"},
            {"迪拜", "Dubai", "25.20", "55.27"},
            {"莫斯科", "Moscow", "55.76", "37.62"},
    };

    private static final int[] ICONS = {
            org.lineageos.coverclock.R.drawable.weather_sunny,
            org.lineageos.coverclock.R.drawable.weather_mostlyclear,
            org.lineageos.coverclock.R.drawable.weather_partlysunny,
            org.lineageos.coverclock.R.drawable.weather_cloudy,
            org.lineageos.coverclock.R.drawable.weather_fog,
            org.lineageos.coverclock.R.drawable.weather_shower,
            org.lineageos.coverclock.R.drawable.weather_rain,
            org.lineageos.coverclock.R.drawable.weather_heavyrain,
            org.lineageos.coverclock.R.drawable.weather_ice,
            org.lineageos.coverclock.R.drawable.weather_snow,
            org.lineageos.coverclock.R.drawable.weather_flurries,
            org.lineageos.coverclock.R.drawable.weather_thunderstorm,
            org.lineageos.coverclock.R.drawable.weather_windy,
    };

    public static final int ICON_SUNNY = 0;
    public static final int ICON_MOSTLY_CLEAR = 1;
    public static final int ICON_PARTLY_SUNNY = 2;
    public static final int ICON_CLOUDY = 3;
    public static final int ICON_FOG = 4;
    public static final int ICON_SHOWER = 5;
    public static final int ICON_RAIN = 6;
    public static final int ICON_HEAVY_RAIN = 7;
    public static final int ICON_ICE = 8;
    public static final int ICON_SNOW = 9;
    public static final int ICON_FLURRIES = 10;
    public static final int ICON_THUNDERSTORM = 11;
    public static final int ICON_WINDY = 12;

    private static volatile boolean sFetching;

    private WeatherRepository() {
    }

    public static String[] cityNames() {
        String[] names = new String[CITIES.length];
        for (int i = 0; i < CITIES.length; i++) {
            names[i] = CITIES[i][0];
        }
        return names;
    }

    public static String defaultCity() {
        return "长春";
    }

    public static String currentCity(Context context) {
        String city = android.provider.Settings.System.getString(
                context.getContentResolver(), "premium_watch_weather_city");
        if (city == null) {
            city = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .getString(KEY_CITY, null);
            if (city != null && coords(city) != null) {
                android.provider.Settings.System.putString(context.getContentResolver(),
                        "premium_watch_weather_city", city);
            }
        }
        if (city == null || coords(city) == null) {
            city = defaultCity();
        }
        return city;
    }

    public static void setCity(Context context, String city) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString(KEY_CITY, city).apply();
        refresh(context);
    }

    private static String[] coords(String name) {
        for (String[] city : CITIES) {
            if (city[0].equals(name) || city[1].equalsIgnoreCase(name)) {
                return city;
            }
        }
        return null;
    }

    public static boolean isUsable(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        return pref.getBoolean(KEY_SAVED, false)
                && currentCity(context).equals(pref.getString(KEY_CITY, ""));
    }

    public static boolean hasFreshData(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (!pref.getBoolean(KEY_SAVED, false)) {
            return false;
        }
        if (!currentCity(context).equals(pref.getString(KEY_CITY, ""))) {
            return false;
        }
        long age = System.currentTimeMillis() - pref.getLong(KEY_TIME, 0L);
        return age >= 0 && age < MAX_AGE_MS;
    }

    public static int iconRes(int index) {
        if (index < 0 || index >= ICONS.length) {
            index = ICON_PARTLY_SUNNY;
        }
        return ICONS[index];
    }

    /** Start a background refresh when the cached data is missing or stale. */
    public static void refreshIfStale(final Context context) {
        if (hasFreshData(context) || sFetching) {
            return;
        }
        refresh(context);
    }

    public static void refresh(final Context context) {
        if (sFetching) {
            return;
        }
        sFetching = true;
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    fetch(app);
                } catch (Throwable t) {
                    Log.w(TAG, "weather refresh failed", t);
                } finally {
                    sFetching = false;
                }
            }
        }, "CoverClockWeather").start();
    }

    private static void fetch(Context context) throws Exception {
        final String city = currentCity(context);
        final String[] info = coords(city);
        if (info == null) {
            return;
        }
        final String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + info[2] + "&longitude=" + info[3]
                + "&current=temperature_2m,weather_code"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                + "&timezone=auto&forecast_days=3";
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent", "CoverClock/1.0");
        try {
            if (connection.getResponseCode() != 200) {
                Log.w(TAG, "HTTP " + connection.getResponseCode());
                return;
            }
            StringBuilder body = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            reader.close();
            JSONObject root = new JSONObject(body.toString());
            JSONObject current = root.getJSONObject("current");
            JSONObject daily = root.getJSONObject("daily");
            JSONArray codes = daily.getJSONArray("weather_code");
            JSONArray max = daily.getJSONArray("temperature_2m_max");
            JSONArray min = daily.getJSONArray("temperature_2m_min");

            final int currentTemp = (int) Math.round(current.getDouble("temperature_2m"));
            final int currentCode = current.getInt("weather_code");
            int code1 = codes.length() > 1 ? codes.getInt(1) : currentCode;
            int code2 = codes.length() > 2 ? codes.getInt(2) : code1;

            SharedPreferences.Editor edit = context.getSharedPreferences(
                    PREF, Context.MODE_PRIVATE).edit();
            edit.putBoolean(KEY_SAVED, true);
            edit.putLong(KEY_TIME, System.currentTimeMillis());
            edit.putString(KEY_CITY, city);
            edit.putFloat(KEY_TEMP, currentTemp);
            edit.putInt(KEY_ICON, iconForCode(currentCode));
            edit.putFloat(KEY_TOMORROW_MIN, (float) min.getDouble(1));
            edit.putFloat(KEY_TOMORROW_MAX, (float) max.getDouble(1));
            edit.putInt(KEY_TOMORROW_ICON, iconForCode(code1));
            edit.putFloat(KEY_AFTER_MIN, (float) min.getDouble(2));
            edit.putFloat(KEY_AFTER_MAX, (float) max.getDouble(2));
            edit.putInt(KEY_AFTER_ICON, iconForCode(code2));
            edit.apply();
            Log.i(TAG, "weather updated: " + city + " " + currentTemp + "C code=" + currentCode);
        } finally {
            connection.disconnect();
        }
    }

    /** WMO weather code -> stock PremiumWatch icon index. */
    public static int iconForCode(int code) {
        switch (code) {
            case 0:
                return ICON_SUNNY;
            case 1:
                return ICON_MOSTLY_CLEAR;
            case 2:
                return ICON_PARTLY_SUNNY;
            case 3:
                return ICON_CLOUDY;
            case 45:
            case 48:
                return ICON_FOG;
            case 51:
            case 53:
            case 55:
            case 56:
            case 57:
                return ICON_SHOWER;
            case 61:
            case 63:
                return ICON_RAIN;
            case 65:
                return ICON_HEAVY_RAIN;
            case 66:
            case 67:
                return ICON_ICE;
            case 71:
            case 73:
            case 75:
                return ICON_SNOW;
            case 77:
                return ICON_FLURRIES;
            case 80:
            case 81:
                return ICON_SHOWER;
            case 82:
                return ICON_HEAVY_RAIN;
            case 85:
            case 86:
                return ICON_FLURRIES;
            case 95:
                return ICON_THUNDERSTORM;
            case 96:
            case 99:
                return ICON_ICE;
            default:
                return ICON_PARTLY_SUNNY;
        }
    }
}
