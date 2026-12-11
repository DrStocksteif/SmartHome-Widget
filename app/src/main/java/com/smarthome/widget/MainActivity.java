package com.smarthome.widget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.*;
import android.view.ViewGroup;
import android.net.Uri;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private static final int PICK_IMAGE = 200;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        prefs = getSharedPreferences(
            "smart_widget", MODE_PRIVATE);

        showSettings();

        if ("add".equals(getIntent().getStringExtra("mode"))) {
            addTask();
        }
    }

    private void showSettings() {

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(20,22,26));

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32,32,32,32);

        scroll.addView(layout);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("SmartHome Widget");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        layout.addView(title);

        label(layout, "Personalisierung");

        button(layout, "Hintergrundbild auswählen", () -> {
            Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION |
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(intent, PICK_IMAGE);
        });

        button(layout, "Hintergrundbild entfernen", () -> {
            prefs.edit().remove("background_uri").apply();
            SmartWidgetProvider.refresh(this);
        });

        slider(layout, "Abdunklung", "darkness", 40);
        slider(layout, "Weichzeichner", "blur", 0);
        slider(layout, "Bereichstransparenz", "transparency", 40);

        Switch whiteText = new Switch(this);
        whiteText.setText("Weiße Schrift");
        whiteText.setTextColor(Color.WHITE);
        whiteText.setChecked(
            prefs.getBoolean("white_text", true));

        whiteText.setOnCheckedChangeListener((b, checked) -> {
            prefs.edit().putBoolean(
                "white_text", checked).apply();
            SmartWidgetProvider.refresh(this);
        });

        layout.addView(whiteText);

        label(layout, "Aufgaben");

        button(layout, "Neue Aufgabe hinzufügen",
            this::addTask);

        label(layout, "Wetter und Standort");

        button(layout, "Standort freigeben", () -> {
            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, 300);
        });

        button(layout, "Hintergrundstandort erlauben", () -> {
            Intent intent = new Intent(
                android.provider.Settings
                    .ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });

        button(layout, "Widget aktualisieren", () -> {
            SmartWidgetProvider.refresh(this);
            Toast.makeText(this, "Widget aktualisiert",
                Toast.LENGTH_SHORT).show();
        });

        button(layout, "Schließen", this::finish);
    }

    private void addTask() {

        EditText input = new EditText(this);
        input.setHint("Neue Aufgabe");

        new AlertDialog.Builder(this)
            .setTitle("Aufgabe hinzufügen")
            .setView(input)
            .setPositiveButton("Speichern", (d,w) -> {
                TaskStore.add(this,
                    input.getText().toString());
                SmartWidgetProvider.refresh(this);

                if ("add".equals(
                    getIntent().getStringExtra("mode"))) {
                    finish();
                }
            })
            .setNegativeButton("Abbrechen", (d,w) -> {
                if ("add".equals(
                    getIntent().getStringExtra("mode"))) {
                    finish();
                }
            })
            .show();
    }

    private void label(LinearLayout layout, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(18);
        label.setTextColor(Color.WHITE);
        label.setPadding(0,32,0,12);
        layout.addView(label);
    }

    private void button(LinearLayout layout,
                        String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        layout.addView(button);
    }

    private void slider(LinearLayout layout,
                        String name, String key, int initial) {

        TextView text = new TextView(this);
        text.setTextColor(Color.WHITE);

        int value = prefs.getInt(key, initial);
        text.setText(name + ": " + value + " %");
        layout.addView(text);

        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(value);
        layout.addView(bar);

        bar.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {

            public void onProgressChanged(
                    SeekBar b, int progress, boolean user) {
                text.setText(name + ": " + progress + " %");
            }

            public void onStartTrackingTouch(SeekBar b) {}

            public void onStopTrackingTouch(SeekBar b) {
                prefs.edit().putInt(
                    key, b.getProgress()).apply();
                SmartWidgetProvider.refresh(MainActivity.this);
            }
        });
    }

    @Override
    protected void onActivityResult(
            int request, int result, Intent data) {

        super.onActivityResult(request, result, data);

        if (request == PICK_IMAGE &&
            result == RESULT_OK && data != null) {

            Uri uri = data.getData();
            if (uri == null) return;

            try {
                getContentResolver()
                    .takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);

                prefs.edit().putString(
                    "background_uri", uri.toString()).apply();

                SmartWidgetProvider.refresh(this);

                Toast.makeText(this,
                    "Hintergrund gespeichert",
                    Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                Toast.makeText(this,
                    "Bild konnte nicht gespeichert werden",
                    Toast.LENGTH_LONG).show();
            }
        }
    }
    }
