package com.smarthome.widget;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

public class TaskStore {

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(
            "smart_widget", Context.MODE_PRIVATE);
    }

    public static JSONArray load(Context context) {
        try {
            return new JSONArray(
                prefs(context).getString("tasks", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static void save(Context context, JSONArray tasks) {
        prefs(context).edit()
            .putString("tasks", tasks.toString())
            .apply();
    }

    public static synchronized void add(Context context, String name) {
        if (name == null || name.trim().isEmpty()) return;

        JSONArray tasks = load(context);

        try {
            JSONObject task = new JSONObject();
            task.put("name", name.trim());
            task.put("done", false);
            tasks.put(task);
            save(context, tasks);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    public static synchronized void toggle(Context context, int index) {
        JSONArray tasks = load(context);
        JSONObject task = tasks.optJSONObject(index);

        if (task != null) {
            try {
                task.put("done", !task.optBoolean("done"));
                save(context, tasks);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    public static synchronized void delete(Context context, int index) {
        JSONArray tasks = load(context);

        if (index >= 0 && index < tasks.length()) {
            tasks.remove(index);
            save(context, tasks);
        }
    }

    public static int completed(Context context) {
        JSONArray tasks = load(context);
        int count = 0;

        for (int i = 0; i < tasks.length(); i++) {
            JSONObject task = tasks.optJSONObject(i);

            if (task != null && task.optBoolean("done")) {
                count++;
            }
        }

        return count;
    }
}
