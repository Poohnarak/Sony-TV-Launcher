package com.poohnarak.sonytvlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int WHITE = Color.rgb(246, 247, 250);
    private static final int MUTED = Color.rgb(145, 151, 163);
    private static final int TILE = Color.rgb(24, 27, 34);
    private static final int TILE_FOCUSED = Color.rgb(43, 49, 61);

    private static final String[] PACKAGES = {
        "com.netflix.ninja",
        "com.google.android.youtube.tv",
        "com.google.android.youtube.tvmusic",
        "in.startv.hotstar.dplus.tv",
        "com.viu.tv",
        "com.iqiyi.i18n.tv",
        "com.tencent.qqlivei18n",
        "com.truedmp.idtv",
        "com.gmm.onehd",
        "com.beci.thaitv3android"
    };

    private static final String[] TITLES = {
        "Netflix", "YouTube", "YouTube Music", "Disney+ Hotstar", "Viu",
        "iQIYI", "WeTV", "TrueID", "one", "Thai TV3"
    };

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private TextView clockView;
    private TextView dateView;

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock();
            clockHandler.postDelayed(this, 30_000L);
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 9, 12));
        getWindow().setNavigationBarColor(Color.rgb(8, 9, 12));
        applyImmersiveMode();
        buildHome();
    }

    private void applyImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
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

    @Override public void onBackPressed() {
        // Keep the home screen available as the TV's launcher surface.
    }

    @Override protected void onPause() {
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    private void buildHome() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setPadding(dp(48), dp(24), dp(48), dp(20));
        root.setBackgroundColor(Color.rgb(8, 9, 12));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView brand = text("BRAVIA", 25, true, WHITE);
        brand.setLetterSpacing(0.12f);
        heading.addView(brand);

        TextView subtitle = text("YOUR ENTERTAINMENT", 10, true, MUTED);
        subtitle.setLetterSpacing(0.18f);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-2, -2);
        subParams.topMargin = dp(3);
        heading.addView(subtitle, subParams);

        header.addView(heading, new LinearLayout.LayoutParams(0, dp(62), 1));

        LinearLayout dateTime = new LinearLayout(this);
        dateTime.setOrientation(LinearLayout.VERTICAL);
        dateTime.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        clockView = text("", 22, true, WHITE);
        clockView.setGravity(Gravity.RIGHT);
        dateView = text("", 11, false, MUTED);
        dateView.setGravity(Gravity.RIGHT);
        dateTime.addView(clockView);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(-2, -2);
        dateParams.topMargin = dp(2);
        dateTime.addView(dateView, dateParams);
        header.addView(dateTime);

        root.addView(header, new LinearLayout.LayoutParams(-1, dp(66)));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);
        grid.setRowCount(2);
        grid.setUseDefaultMargins(false);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);

        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        gridParams.topMargin = dp(17);
        gridParams.bottomMargin = dp(13);
        root.addView(grid, gridParams);

        for (int i = 0; i < PACKAGES.length; i++) {
            addAppTile(grid, PACKAGES[i], TITLES[i], i);
        }

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setOrientation(LinearLayout.HORIZONTAL);

        TextView count = text("10 APPS", 10, true, MUTED);
        count.setLetterSpacing(0.16f);
        footer.addView(count, new LinearLayout.LayoutParams(0, dp(54), 1f));

        footer.addView(dockButton("LIVE TV", true, this::openLiveTv));
        footer.addView(dockButton("SETTINGS", false, this::openSettings));

        root.addView(footer, new LinearLayout.LayoutParams(-1, dp(58)));
        setContentView(root);
        root.post(() -> {
            if (grid.getChildCount() > 0) {
                grid.getChildAt(0).requestFocus();
            }
        });
    }

    private void addAppTile(GridLayout grid, String packageName, String title, int index) {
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
        tile.setPadding(dp(8), dp(10), dp(8), dp(8));
        tile.setContentDescription(title);

        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (resolved != null) {
            try { icon.setImageDrawable(resolved.loadIcon(pm)); }
            catch (Exception ignored) { }
        } else {
            icon.setImageResource(android.R.drawable.sym_def_app_icon);
            icon.setAlpha(0.45f);
        }
        tile.addView(icon, new LinearLayout.LayoutParams(dp(68), dp(68)));

        TextView label = text(title, 14, true, WHITE);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(0, dp(10), 0, 0);
        tile.addView(label, new LinearLayout.LayoutParams(-1, -2));

        applyTileState(tile, false);
        tile.setOnFocusChangeListener((view, focused) -> applyTileState(tile, focused));
        tile.setOnClickListener(view -> launchApp(packageName, title));

        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = 0;
        params.columnSpec = GridLayout.spec(index % 5, 1, 1f);
        params.rowSpec = GridLayout.spec(index / 5, 1, 1f);
        params.setMargins(dp(8), dp(8), dp(8), dp(8));
        grid.addView(tile, params);
    }

    private void applyTileState(View tile, boolean focused) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(focused ? TILE_FOCUSED : TILE);
        background.setCornerRadius(dp(18));
        if (focused) {
            background.setStroke(dp(2), Color.rgb(238, 241, 247));
        } else {
            background.setStroke(dp(1), Color.rgb(37, 41, 49));
        }
        tile.setBackground(background);
        tile.animate().scaleX(focused ? 1.045f : 1f)
            .scaleY(focused ? 1.045f : 1f).setDuration(120).start();
        tile.setElevation(focused ? dp(8) : dp(1));
    }

    private void launchApp(String packageName, String title) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        intent.setPackage(packageName);
        try {
            ResolveInfo match = null;
            for (ResolveInfo item : getPackageManager().queryIntentActivities(intent, 0)) {
                if (item.activityInfo != null && item.activityInfo.enabled) {
                    match = item;
                    break;
                }
            }
            if (match == null) {
                Toast.makeText(this, title + " is not available", Toast.LENGTH_SHORT).show();
                return;
            }
            intent.setClassName(match.activityInfo.packageName, match.activityInfo.name);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, "Unable to open " + title, Toast.LENGTH_SHORT).show();
        }
    }

    private View dockButton(String label, boolean primary, Runnable action) {
        TextView button = text(label, 11, true, primary ? WHITE : Color.rgb(202, 207, 216));
        button.setGravity(Gravity.CENTER);
        button.setLetterSpacing(0.08f);
        button.setPadding(dp(22), 0, dp(22), 0);
        button.setFocusable(true);
        button.setClickable(true);
        button.setBackground(dockBackground(false, primary));
        button.setOnFocusChangeListener((view, focused) -> {
            button.setBackground(dockBackground(focused, primary));
            button.animate().scaleX(focused ? 1.04f : 1f)
                .scaleY(focused ? 1.04f : 1f).setDuration(100).start();
        });
        button.setOnClickListener(view -> action.run());

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(44));
        params.leftMargin = dp(8);
        return addDockMargins(button, params);
    }

    private View addDockMargins(View view, LinearLayout.LayoutParams params) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setGravity(Gravity.CENTER);
        wrapper.addView(view, params);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(-2, -1));
        return wrapper;
    }

    private GradientDrawable dockBackground(boolean focused, boolean primary) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(focused ? Color.rgb(57, 64, 78)
            : (primary ? Color.rgb(34, 39, 49) : Color.rgb(20, 23, 29)));
        drawable.setCornerRadius(dp(22));
        drawable.setStroke(focused ? dp(2) : dp(1),
            focused ? Color.WHITE : Color.rgb(47, 52, 62));
        return drawable;
    }

    private void openLiveTv() {
        launchApp("com.sony.dtv.tvx", "Live TV");
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (Exception error) {
            Toast.makeText(this, "Settings is not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateClock() {
        if (clockView == null || dateView == null) return;
        Date now = new Date();
        clockView.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        dateView.setText(new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now));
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
