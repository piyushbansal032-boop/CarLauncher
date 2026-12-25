package com.car.launcher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("slots", MODE_PRIVATE);
        LinearLayout root = box(LinearLayout.VERTICAL);
        root.setBackground(new Wallpaper());
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout top = box(LinearLayout.HORIZONTAL);

        LinearLayout left = box(LinearLayout.VERTICAL);
        TextClock time = new TextClock(this);
        time.setTextSize(48);
        time.setTextColor(Color.WHITE);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, d MMM");
        date.setFormat24Hour("EEEE, d MMM");
        date.setTextColor(Color.LTGRAY);
        left.addView(time);
        left.addView(date);
        add(left, slot("Apple CarPlay", "carplay"));
        add(left, slot("Android Auto", "auto"));
        add(left, button("Voice assistant", v -> open(new Intent(Intent.ACTION_VOICE_COMMAND))));
        add(top, left);

        LinearLayout nav = box(LinearLayout.VERTICAL);
        add(nav, place("Go home", "home"));
        add(nav, place("Go to work", "work"));
        add(top, nav);

        LinearLayout media = box(LinearLayout.VERTICAL);
        add(media, button("Previous", v -> key(KeyEvent.KEYCODE_MEDIA_PREVIOUS)));
        add(media, button("Play / Pause", v -> key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
        add(media, button("Next", v -> key(KeyEvent.KEYCODE_MEDIA_NEXT)));
        add(top, media);
        root.addView(top, new LinearLayout.LayoutParams(-1, 0, 4));

        LinearLayout dock = box(LinearLayout.HORIZONTAL);
        for (String name : new String[]{"Maps", "Music", "Phone", "Radio", "Camera"})
            add(dock, slot(name, name.toLowerCase(Locale.ROOT)));
        add(dock, button("All apps", v -> pick(null)));
        root.addView(dock, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout tools = box(LinearLayout.HORIZONTAL);
        add(tools, slot("Equaliser", "equaliser"));
        add(tools, slot("Video", "video"));
        add(tools, button("Bluetooth", v -> open(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))));
        add(tools, button("Wi-Fi", v -> open(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))));
        add(tools, button("Settings", v -> open(new Intent(android.provider.Settings.ACTION_SETTINGS))));
        root.addView(tools, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override public void onBackPressed() { }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }

    private void add(LinearLayout parent, View child) {
        boolean row = parent.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(row ? 0 : -1, row ? -1 : 0, 1);
        p.setMargins(dp(5), dp(5), dp(5), dp(5));
        parent.addView(child, p);
    }

    private Button button(String text, View.OnClickListener click) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(16);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(120, 12, 18, 38));
        bg.setStroke(dp(1), Color.argb(90, 255, 255, 255));
        bg.setCornerRadius(dp(14));
        btn.setBackground(bg);
        btn.setOnClickListener(click);
        return btn;
    }

    // Tap opens the chosen app; long-press changes it.
    private Button slot(String label, String key) {
        Button btn = button(label, v -> {
            String pkg = prefs.getString(key, null);
            Intent i = pkg == null ? null : getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) pick(key); else open(i);
        });
        btn.setOnLongClickListener(v -> { pick(key); return true; });
        return btn;
    }

    private Button place(String label, String key) {
        Button btn = button(label, v -> {
            String address = prefs.getString(key, "");
            if (address.isEmpty()) edit(label, key);
            else open(new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(address))));
        });
        btn.setOnLongClickListener(v -> { edit(label, key); return true; });
        return btn;
    }

    private void edit(String title, String key) {
        EditText input = new EditText(this);
        input.setText(prefs.getString(key, ""));
        input.setHint("Address");
        new AlertDialog.Builder(this).setTitle(title).setView(input)
            .setPositiveButton("Save", (d, w) -> prefs.edit().putString(key, input.getText().toString().trim()).apply())
            .setNegativeButton("Cancel", null).show();
    }

    private void pick(String key) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        CharSequence[] names = new CharSequence[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(pm);
        new AlertDialog.Builder(this).setTitle(key == null ? "All apps" : "Choose an app")
            .setItems(names, (d, i) -> {
                String pkg = apps.get(i).activityInfo.packageName;
                if (key != null) prefs.edit().putString(key, pkg).apply();
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) open(launch);
            }).show();
    }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException | SecurityException e) { Toast.makeText(this, "No app can do this", Toast.LENGTH_SHORT).show(); }
    }

    private void key(int code) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    // Sunset sky, sun and road, drawn in code so no image file is needed.
    private static class Wallpaper extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(android.graphics.Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), y = h * 0.62f;
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, y,
                new int[]{0xFF070B24, 0xFF3B1D6E, 0xFFFF7A59}, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, y, p);
            p.setShader(null);
            p.setColor(0xFFFFC46B);
            c.drawArc(w / 2 - h * 0.18f, y - h * 0.18f, w / 2 + h * 0.18f, y + h * 0.18f, 180, 180, true, p);
            p.setColor(0xFF0A0D1C);
            c.drawRect(0, y, w, h, p);
            p.setColor(0xFF35E0FF);
            p.setStrokeWidth(h * 0.006f);
            c.drawLine(0, y, w, y, p);
            for (int i = -4; i <= 4; i++) c.drawLine(w / 2 + i * w * 0.02f, y, w / 2 + i * w * 0.22f, h, p);
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }
}
