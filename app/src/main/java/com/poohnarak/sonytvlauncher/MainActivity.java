package com.poohnarak.sonytvlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int WHITE = Color.rgb(250, 248, 249);
    private static final int MUTED = Color.rgb(190, 174, 180);
    private static final String[] PACKAGES = {
        "com.netflix.ninja",
        "com.google.android.youtube.tv",
        "in.startv.hotstar.dplus.tv",
        "com.viu.tv",
        "com.iqiyi.i18n.tv",
        "com.tencent.qqlivei18n",
        "com.truedmp.idtv",
        "com.gmm.onehd",
        "com.beci.thaitv3android",
        "com.google.android.youtube.tvmusic"
    };
    private static final String[] TITLES = {
        "Netflix", "YouTube", "Disney+ Hotstar", "Viu", "iQIYI",
        "WeTV", "TrueID", "one", "Thai TV3", "YouTube Music"
    };

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private TextView clockView, dateView, greetingView;
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock();
            clockHandler.postDelayed(this, 30_000L);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        applyImmersiveMode();
        buildHome();
    }

    private void applyImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveMode();
    }

    @Override protected void onResume() {
        super.onResume();
        clockHandler.removeCallbacks(clockTick);
        clockTick.run();
    }

    @Override protected void onPause() {
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override public void onBackPressed() {
        // Stay on the launcher home screen.
    }

    private void buildHome() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setPadding(dp(42), dp(22), dp(42), dp(20));
        GradientDrawable wallpaper = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] { Color.rgb(66, 5, 12), Color.rgb(31, 2, 6), Color.rgb(5, 5, 7) }
        );
        root.setBackground(wallpaper);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_VERTICAL);

        greetingView = text("GOOD EVENING", 12, true, MUTED);
        greetingView.setLetterSpacing(0.22f);
        left.addView(greetingView);

        LinearLayout timeLine = new LinearLayout(this);
        timeLine.setGravity(Gravity.CENTER_VERTICAL);
        clockView = text("--:--", 48, false, WHITE);
        timeLine.addView(clockView);
        TextView separator = text("  |  ", 20, false, Color.rgb(118, 87, 95));
        timeLine.addView(separator);
        dateView = text("", 14, false, MUTED);
        dateView.setLetterSpacing(0.12f);
        timeLine.addView(dateView);
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(-2, -2);
        timeParams.topMargin = dp(2);
        left.addView(timeLine, timeParams);
        header.addView(left, new LinearLayout.LayoutParams(0, dp(92), 1f));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(headerButton("◉  Wi-Fi", this::openWifiSettings));
        actions.addView(headerButton("⚙  Settings", this::openSettings));
        header.addView(actions);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(102)));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        contentParams.topMargin = dp(4);
        contentParams.bottomMargin = dp(2);
        root.addView(content, contentParams);

        TextView section1 = text("YOUR ENTERTAINMENT", 18, false, WHITE);
        section1.setLetterSpacing(0.04f);
        LinearLayout.LayoutParams heading1 = new LinearLayout.LayoutParams(-1, dp(32));
        heading1.leftMargin = dp(8);
        content.addView(section1, heading1);
        LinearLayout row1 = appShelf(0, 5);
        content.addView(row1, new LinearLayout.LayoutParams(-1, dp(128)));

        TextView section2 = text("MORE TO WATCH", 18, false, WHITE);
        section2.setLetterSpacing(0.04f);
        LinearLayout.LayoutParams heading2 = new LinearLayout.LayoutParams(-1, dp(32));
        heading2.leftMargin = dp(8);
        heading2.topMargin = dp(16);
        content.addView(section2, heading2);
        LinearLayout row2 = appShelf(5, 5);
        content.addView(row2, new LinearLayout.LayoutParams(-1, dp(128)));

        setContentView(root);
        root.post(() -> {
            if (row1.getChildCount() > 0) row1.getChildAt(0).requestFocus();
        });
    }

    private LinearLayout appShelf(int start, int count) {
        LinearLayout shelf = new LinearLayout(this);
        shelf.setOrientation(LinearLayout.HORIZONTAL);
        shelf.setGravity(Gravity.CENTER_VERTICAL);
        shelf.setPadding(dp(3), dp(5), dp(3), dp(5));
        GradientDrawable tray = new GradientDrawable();
        tray.setColor(Color.argb(115, 17, 15, 20));
        tray.setCornerRadius(dp(25));
        tray.setStroke(dp(1), Color.argb(90, 170, 145, 155));
        shelf.setBackground(tray);
        for (int i = start; i < Math.min(start + count, PACKAGES.length); i++) {
            shelf.addView(appTile(PACKAGES[i], TITLES[i]),
                new LinearLayout.LayoutParams(0, -1, 1f));
        }
        return shelf;
    }

    private View appTile(String packageName, String title) {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        query.setPackage(packageName);
        ResolveInfo resolved = null;
        try {
            for (ResolveInfo item : pm.queryIntentActivities(query, 0)) {
                if (item.activityInfo != null && item.activityInfo.enabled) {
                    resolved = item;
                    break;
                }
            }
        } catch (Exception ignored) { }

        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setClickable(true);
        tile.setClipChildren(false);
        tile.setPadding(dp(5), dp(5), dp(5), dp(4));
        tile.setContentDescription(title);

        LinearLayout logoCard = new LinearLayout(this);
        logoCard.setGravity(Gravity.CENTER);
        GradientDrawable logoBg = new GradientDrawable();
        logoBg.setColor(Color.rgb(247, 246, 247));
        logoBg.setCornerRadius(dp(12));
        logoCard.setBackground(logoBg);
        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (resolved != null) {
            try { icon.setImageDrawable(resolved.loadIcon(pm)); }
            catch (Exception ignored) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
        } else {
            icon.setImageResource(android.R.drawable.sym_def_app_icon);
            icon.setAlpha(0.45f);
        }
        logoCard.addView(icon, new LinearLayout.LayoutParams(dp(70), dp(62)));
        tile.addView(logoCard, new LinearLayout.LayoutParams(dp(112), dp(72)));

        TextView label = text(title, 11, true, WHITE);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, dp(25));
        labelParams.topMargin = dp(3);
        tile.addView(label, labelParams);

        applyTileState(tile, false);
        tile.setOnFocusChangeListener((view, focused) -> applyTileState(tile, focused));
        tile.setOnClickListener(view -> launchApp(packageName, title));
        return tile;
    }

    private void applyTileState(View tile, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(focused ? Color.argb(110, 255, 255, 255) : Color.TRANSPARENT);
        bg.setCornerRadius(dp(18));
        if (focused) bg.setStroke(dp(2), Color.WHITE);
        tile.setBackground(bg);
        tile.animate().scaleX(focused ? 1.07f : 1f)
            .scaleY(focused ? 1.07f : 1f).setDuration(130).start();
        tile.setElevation(focused ? dp(9) : 0);
    }

    private View headerButton(String label, Runnable action) {
        TextView button = text(label, 14, true, WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(20), 0, dp(20), 0);
        button.setFocusable(true);
        button.setClickable(true);
        button.setBackground(pillBackground(false));
        button.setOnFocusChangeListener((v, focused) -> button.setBackground(pillBackground(focused)));
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(46));
        params.leftMargin = dp(10);
        button.setLayoutParams(params);
        return button;
    }

    private GradientDrawable pillBackground(boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(focused ? Color.rgb(85, 65, 73) : Color.argb(115, 90, 75, 82));
        bg.setCornerRadius(dp(26));
        bg.setStroke(dp(focused ? 2 : 1), focused ? WHITE : Color.argb(125, 190, 170, 180));
        return bg;
    }

    private void launchApp(String packageName, String title) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        intent.setPackage(packageName);
        try {
            ResolveInfo match = null;
            for (ResolveInfo item : getPackageManager().queryIntentActivities(intent, 0)) {
                if (item.activityInfo != null && item.activityInfo.enabled) { match = item; break; }
            }
            if (match == null) {
                Toast.makeText(this, title + " is not installed or unavailable", Toast.LENGTH_SHORT).show();
                return;
            }
            intent.setClassName(match.activityInfo.packageName, match.activityInfo.name);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, "Unable to open " + title, Toast.LENGTH_SHORT).show();
        }
    }

    private void openWifiSettings() {
        try { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        catch (Exception error) { openSettings(); }
    }

    private void openSettings() {
        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        catch (Exception error) {
            Toast.makeText(this, "Settings is not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateClock() {
        if (clockView == null || dateView == null || greetingView == null) return;
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "GOOD MORNING" : (hour < 18 ? "GOOD AFTERNOON" : "GOOD EVENING");
        greetingView.setText(greeting);
        clockView.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date()));
        dateView.setText(new SimpleDateFormat("EEEE  d MMMM", Locale.getDefault()).format(new Date()).toUpperCase(Locale.getDefault()));
    }

    private TextView text(String value, int size, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}