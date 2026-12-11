package com.smarthome.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;

public class SmartWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager manager,
                         int[] widgetIds) {

        for (int id : widgetIds) {
            updateWidget(context, manager, id);
        }

        final PendingResult pending = goAsync();

        new Thread(() -> {
            try {
                Weather.update(context);
                refresh(context);
            } finally {
                pending.finish();
            }
        }).start();
    }

    public static void refresh(Context context) {

        AppWidgetManager manager =
            AppWidgetManager.getInstance(context);

        int[] ids = manager.getAppWidgetIds(
            new ComponentName(context,
                SmartWidgetProvider.class));

        for (int id : ids) {
            updateWidget(context, manager, id);
        }
    }

    public static void updateWidget(
            Context context,
            AppWidgetManager manager,
            int widgetId) {

        RemoteViews views = new RemoteViews(
            context.getPackageName(),
            R.layout.widget_layout);

        Intent chat = context.getPackageManager()
            .getLaunchIntentForPackage("com.openai.chatgpt");

        if (chat == null) {
            chat = new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://chatgpt.com"));
        }

        views.setOnClickPendingIntent(
            R.id.chatgpt_button,
            PendingIntent.getActivity(context, 100, chat,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE));

        Intent add = new Intent(context, MainActivity.class);
        add.putExtra("mode", "add");

        views.setOnClickPendingIntent(
            R.id.add_task,
            PendingIntent.getActivity(context, 101, add,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE));

        Intent settings = new Intent(
            context, MainActivity.class);

        settings.putExtra("mode", "settings");

        views.setOnClickPendingIntent(
            R.id.settings_button,
            PendingIntent.getActivity(context, 102, settings,
                PendingIntent.FLAG_UPDATE_CURRENT |
                PendingIntent.FLAG_IMMUTABLE));

        boolean whiteText = context.getSharedPreferences(
            "smart_widget", Context.MODE_PRIVATE)
            .getBoolean("white_text", true);

        int textColor = whiteText
            ? Color.WHITE : Color.BLACK;

        JSONArray tasks = TaskStore.load(context);

        views.removeAllViews(R.id.tasks_container);

        for (int i = 0; i < tasks.length(); i++) {

            JSONObject task = tasks.optJSONObject(i);

            if (task == null) continue;

            boolean done = task.optBoolean("done");

            RemoteViews row = new RemoteViews(
                context.getPackageName(),
                R.layout.task_row);

            row.setTextViewText(
                R.id.task_name, task.optString("name"));

            row.setTextViewText(
                R.id.task_check, done ? "☑" : "☐");

            row.setTextColor(
                R.id.task_name, textColor);

            row.setTextColor(
                R.id.task_delete, textColor);

            row.setInt(R.id.task_name, "setPaintFlags",
                Paint.ANTI_ALIAS_FLAG |
                (done ? Paint.STRIKE_THRU_TEXT_FLAG : 0));

            row.setOnClickPendingIntent(
                R.id.task_check,
                taskAction(context, "toggle", i));

            row.setOnClickPendingIntent(
                R.id.task_name,
                taskAction(context, "toggle", i));

            row.setOnClickPendingIntent(
                R.id.task_delete,
                taskAction(context, "delete", i));

            views.addView(R.id.tasks_container, row);
        }

        int completed = TaskStore.completed(context);
        int total = tasks.length();

        int percent = total == 0 ? 0 :
            Math.round(completed * 100f / total);

        views.setTextViewText(R.id.progress_text,
            completed + " von " + total +
            " erledigt · " + percent + " %");

        views.setProgressBar(
            R.id.task_progress, 100, percent, false);

        Appearance.apply(context, views);
        Weather.apply(context, views);

        manager.updateAppWidget(widgetId, views);
    }

    private static PendingIntent taskAction(
            Context context, String action, int index) {

        Intent intent = new Intent(
            context, SmartWidgetProvider.class);

        intent.setAction(
            "com.smarthome.widget." + action);

        intent.putExtra("index", index);

        return PendingIntent.getBroadcast(
            context,
            1000 + index * 2 +
                (action.equals("delete") ? 1 : 0),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT |
            PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        super.onReceive(context, intent);

        String action = intent.getAction();
        int index = intent.getIntExtra("index", -1);

        if ("com.smarthome.widget.toggle".equals(action)) {
            TaskStore.toggle(context, index);
            refresh(context);
        }

        if ("com.smarthome.widget.delete".equals(action)) {
            TaskStore.delete(context, index);
            refresh(context);
        }
    }
}
