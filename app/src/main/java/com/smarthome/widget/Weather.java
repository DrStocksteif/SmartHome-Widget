package com.smarthome.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationManager;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.net.URL;
import java.net.HttpURLConnection;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.Locale;

public class Weather {

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(
            "smart_widget", Context.MODE_PRIVATE);
    }

    public static void apply(Context context, RemoteViews views) {

        views.setTextViewText(
            R.id.weather,
            prefs(context).getString(
                "weather_current", "☁ --°"));

        views.setTextViewText(
            R.id.weather_details,
            prefs(context).getString(
                "weather_details", "Standort erforderlich"));
    }

    public static synchronized void update(Context context) {

        HttpURLConnection connection = null;

        try {
            LocationManager manager =
                (LocationManager) context.getSystemService(
                    Context.LOCATION_SERVICE);

            Location best = null;

            for (String provider : manager.getProviders(true)) {
                try {
                    Location location =
                        manager.getLastKnownLocation(provider);

                    if (location != null &&
                        (best == null ||
                         location.getTime() > best.getTime())) {
                        best = location;
                    }
                } catch (Exception ignored) {}
            }

            if (best == null) return;

            String address = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast" +
                "?latitude=%.3f&longitude=%.3f" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=1",
                best.getLatitude(),
                best.getLongitude());

            connection = (HttpURLConnection)
                new URL(address).openConnection();

            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);

            if (connection.getResponseCode() != 200) return;

            ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

            try (InputStream input =
                connection.getInputStream()) {

                byte[] bytes = new byte[4096];
                int length;

                while ((length = input.read(bytes)) != -1) {
                    buffer.write(bytes, 0, length);
                }
            }

            JSONObject data = new JSONObject(
                buffer.toString("UTF-8"));

            JSONObject current =
                data.getJSONObject("current");

            JSONObject daily =
                data.getJSONObject("daily");

            int temperature = (int) Math.round(
                current.getDouble("temperature_2m"));

            int code = current.getInt("weather_code");
            boolean day = current.getInt("is_day") == 1;

            int high = (int) Math.round(
                daily.getJSONArray("temperature_2m_max")
                    .getDouble(0));

            int low = (int) Math.round(
                daily.getJSONArray("temperature_2m_min")
                    .getDouble(0));

            prefs(context).edit()
                .putString("weather_current",
                    symbol(code, day) + " " + temperature + "°")
                .putString("weather_details",
                    description(code) +
                    "\nH: " + high + "°  T: " + low + "°")
                .putLong("weather_updated",
                    System.currentTimeMillis())
                .apply();

        } catch (Exception e) {
            android.util.Log.w(
                "SmartWidget", "Wetterabfrage fehlgeschlagen", e);

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String symbol(int code, boolean day) {

        if (code == 0) return day ? "☀️" : "🌙";
        if (code <= 2) return day ? "🌤️" : "☁️";
        if (code == 3) return "☁️";
        if (code <= 48) return "🌫️";
        if (code >= 95) return "⛈️";
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 85 && code <= 86) return "❄️";
        if (code == 66 || code == 67) return "🌧️";
        return "🌧️";
    }

    private static String description(int code) {

        if (code == 0) return "Klar";
        if (code <= 2) return "Teilweise bewölkt";
        if (code == 3) return "Bewölkt";
        if (code <= 48) return "Nebel";
        if (code <= 57) return "Nieselregen";
        if (code >= 95) return "Gewitter";
        if (code >= 71 && code <= 77) return "Schnee";
        if (code >= 85 && code <= 86) return "Schneeschauer";
        return "Regen";
    }
}
