package com.smarthome.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.widget.RemoteViews;
import java.io.InputStream;

public class Appearance {

    public static void apply(Context context, RemoteViews views) {

        SharedPreferences prefs =
            context.getSharedPreferences(
                "smart_widget", Context.MODE_PRIVATE);

        String image = prefs.getString("background_uri", "");
        int darkness = prefs.getInt("darkness", 40);
        int blur = prefs.getInt("blur", 0);
        int transparency = prefs.getInt("transparency", 40);

        int textColor = prefs.getBoolean("white_text", true)
            ? Color.WHITE : Color.BLACK;

        if (!image.isEmpty()) {
            try {
                Uri uri = Uri.parse(image);

                BitmapFactory.Options options =
                    new BitmapFactory.Options();

                options.inJustDecodeBounds = true;

                try (InputStream stream =
                    context.getContentResolver()
                        .openInputStream(uri)) {
                    BitmapFactory.decodeStream(
                        stream, null, options);
                }

                options.inSampleSize = 1;

                while (options.outWidth /
                        options.inSampleSize > 800 ||
                       options.outHeight /
                        options.inSampleSize > 800) {
                    options.inSampleSize *= 2;
                }

                options.inJustDecodeBounds = false;

                Bitmap bitmap;

                try (InputStream stream =
                    context.getContentResolver()
                        .openInputStream(uri)) {
                    bitmap = BitmapFactory.decodeStream(
                        stream, null, options);
                }

                if (bitmap != null) {
                    if (blur > 0) {
                        bitmap = soften(bitmap, blur);
                    }

                    views.setImageViewBitmap(
                        R.id.background_image, bitmap);
                }

            } catch (Exception e) {
                views.setImageViewResource(
                    R.id.background_image, 0);
            }

        } else {
            views.setImageViewResource(
                R.id.background_image, 0);
        }

        views.setInt(
            R.id.background_overlay,
            "setBackgroundColor",
            Color.argb(darkness * 255 / 100, 0, 0, 0));

        views.setInt(
            R.id.chatgpt_button,
            "setBackgroundColor",
            Color.argb(
                (100 - transparency) * 255 / 100,
                39, 42, 49));

        int[] textIds = {
            R.id.clock,
            R.id.date,
            R.id.weather,
            R.id.weather_details,
            R.id.chatgpt_button,
            R.id.tasks_title,
            R.id.add_task,
            R.id.progress_text,
            R.id.settings_button
        };

        for (int id : textIds) {
            views.setTextColor(id, textColor);
        }
    }

    private static Bitmap soften(Bitmap bitmap, int amount) {

        int factor = 1 + amount / 5;

        Bitmap small = Bitmap.createScaledBitmap(
            bitmap,
            Math.max(1, bitmap.getWidth() / factor),
            Math.max(1, bitmap.getHeight() / factor),
            true);

        return Bitmap.createScaledBitmap(
            small,
            bitmap.getWidth(),
            bitmap.getHeight(),
            true);
    }
}
