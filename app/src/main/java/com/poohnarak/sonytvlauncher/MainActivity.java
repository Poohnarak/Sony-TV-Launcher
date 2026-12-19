package com.poohnarak.sonytvlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {
    private static final String BG = "#08090B";
    private static final String[] PACKAGES = {
        "com.netflix.ninja", "com.google.android.youtube.tv", "com.google.android.youtube.tvmusic",
        "in.startv.hotstar.dplus.tv", "com.viu.tv", "com.iqiyi.i18n.tv",
        "com.tencent.qqlivei18n", "com.truedmp.idtv", "com.gmm.onehd", "com.beci.thaitv3android"
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        getWindow().setStatusBarColor(Color.parseColor(BG));
        getWindow().setNavigationBarColor(Color.parseColor(BG));
        buildHome();
    }
    private void buildHome() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(42, 28, 42, 22); root.setBackgroundColor(Color.parseColor(BG));
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setOrientation(LinearLayout.HORIZONTAL);
        TextView brand = text("TV", 24, true, "#FFFFFF"); header.addView(brand, new LinearLayout.LayoutParams(0, 58, 1));
        TextView hint = text("HOME", 13, true, "#777B84"); hint.setGravity(Gravity.CENTER_VERTICAL); header.addView(hint);
        root.addView(header);
        GridLayout grid = new GridLayout(this); grid.setColumnCount(5); grid.setRowCount(2); grid.setUseDefaultMargins(false);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, 0, 1); gp.topMargin = 20; gp.bottomMargin = 14; root.addView(grid, gp);
        for (String pkg : PACKAGES) addApp(grid, pkg);
        LinearLayout dock = new LinearLayout(this); dock.setGravity(Gravity.CENTER); dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.addView(dockItem("INPUTS", "#242832")); dock.addView(dockItem("SETTINGS", "#242832"));
        root.addView(dock, new LinearLayout.LayoutParams(-1, 54));
        setContentView(root);
    }
    private void addApp(GridLayout grid, String pkg) {
        PackageManager pm = getPackageManager(); Intent query = new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER); query.setPackage(pkg);
        List<ResolveInfo> found = pm.queryIntentActivities(query, 0);
        String label = pkg;
        android.graphics.drawable.Drawable icon = null;
        if (!found.isEmpty()) { ResolveInfo ri = found.get(0); label = ri.loadLabel(pm).toString(); icon = ri.loadIcon(pm); }
        final String packageName = pkg;
        LinearLayout tile = new LinearLayout(this); tile.setOrientation(LinearLayout.VERTICAL); tile.setGravity(Gravity.CENTER); tile.setFocusable(true); tile.setFocusableInTouchMode(true); tile.setClickable(true); tile.setPadding(8, 8, 8, 8);
        GradientDrawable normal = new GradientDrawable(); normal.setColor(Color.parseColor("#171A20")); normal.setCornerRadius(18); tile.setBackground(normal);
        ImageView image = new ImageView(this); if (icon != null) image.setImageDrawable(icon); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tile.addView(image, new LinearLayout.LayoutParams(68, 68));
        TextView name = text(label, 13, true, "#EDEEF2"); name.setGravity(Gravity.CENTER); name.setMaxLines(1); name.setPadding(0, 10, 0, 0); tile.addView(name);
        tile.setOnFocusChangeListener((v, focused) -> { GradientDrawable d = new GradientDrawable(); d.setColor(Color.parseColor(focused ? "#343B49" : "#171A20")); d.setCornerRadius(18); if (focused) { d.setStroke(3, Color.WHITE); v.setScaleX(1.04f); v.setScaleY(1.04f); } else { v.setScaleX(1f); v.setScaleY(1f); } v.setBackground(d); });
        tile.setOnClickListener(v -> launch(packageName));
        GridLayout.LayoutParams p = new GridLayout.LayoutParams(); p.width = 0; p.height = -1; p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); p.setMargins(9, 9, 9, 9); grid.addView(tile, p);
    }
    private void launch(String pkg) {
        Intent i = new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER); i.setPackage(pkg);
        List<ResolveInfo> matches = getPackageManager().queryIntentActivities(i, 0);
        if (matches.isEmpty()) { Toast.makeText(this, "App not found: " + pkg, Toast.LENGTH_SHORT).show(); return; }
        i.setClassName(matches.get(0).activityInfo.packageName, matches.get(0).activityInfo.name); startActivity(i);
    }
    private View dockItem(String label, String color) { TextView v = text(label, 12, true, "#C8CBD2"); v.setGravity(Gravity.CENTER); v.setBackgroundColor(Color.parseColor(color)); v.setPadding(28, 0, 28, 0); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -1); p.setMargins(8, 0, 8, 0); v.setFocusable(true); v.setClickable(true); return wrapDock(v, p); }
    private View wrapDock(TextView v, LinearLayout.LayoutParams p) { LinearLayout box = new LinearLayout(this); box.addView(v, p); return box; }
    private TextView text(String s, int size, boolean bold, String color) { TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(Color.parseColor(color)); if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return v; }
}
