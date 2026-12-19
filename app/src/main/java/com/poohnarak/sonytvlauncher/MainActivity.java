package com.poohnarak.sonytvlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int WHITE = Color.rgb(250, 248, 249);
    private static final int MUTED = Color.rgb(190, 174, 180);
    private static final int LOCATION_REQUEST = 71;
    private static final int MAX_HOME_APPS = 10;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView clockView, dateView, greetingView, wifiButton;
    private LinearLayout root, content;
    private List<AppEntry> allApps = new ArrayList<>();
    private List<String> favorites = new ArrayList<>();
    private boolean favoritesInitialized = false;

    private static class AppEntry {
        String packageName, title;
        android.graphics.drawable.Drawable icon;
        AppEntry(String p, String t, android.graphics.drawable.Drawable i) {
            packageName = p; title = t; icon = i;
        }
    }

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock();
            handler.postDelayed(this, 30000L);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        loadApps();
        loadFavorites();
        buildHome();
        requestWifiPermissionIfNeeded();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(clockTick);
        clockTick.run();
        refreshWifiLabel();
        loadApps();
    }

    @Override protected void onPause() {
        handler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override public void onBackPressed() { }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<AppEntry> found = new ArrayList<>();
        int[] flags = {0};
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN);
            query.addCategory(category);
            try {
                for (ResolveInfo ri : pm.queryIntentActivities(query, 0)) {
                    if (ri.activityInfo == null || !ri.activityInfo.enabled) continue;
                    String pkg = ri.activityInfo.packageName;
                    if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
                    try {
                        found.add(new AppEntry(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm)));
                    } catch (Exception ignored) { }
                }
            } catch (Exception ignored) { }
        }
        Collections.sort(found, (a,b) -> a.title.compareToIgnoreCase(b.title));
        allApps = found;
        if (!favoritesInitialized) {
            favorites.clear();
            String[] defaults = {"com.netflix.ninja","com.google.android.youtube.tv",
                "in.startv.hotstar.dplus.tv","com.viu.tv","com.iqiyi.i18n.tv",
                "com.tencent.qqlivei18n","com.truedmp.idtv","com.gmm.onehd",
                "com.beci.thaitv3android","com.google.android.youtube.tvmusic"};
            for (String pkg : defaults) if (findApp(pkg) != null) favorites.add(pkg);
            favoritesInitialized = true;
        } else {
            favorites.removeIf(pkg -> findApp(pkg) == null);
        }
    }

    private AppEntry findApp(String pkg) {
        for (AppEntry app : allApps) if (app.packageName.equals(pkg)) return app;
        return null;
    }

    private void loadFavorites() {
        String saved = getSharedPreferences("launcher", MODE_PRIVATE).getString("favorites", null);
        if (saved == null) return;
        favoritesInitialized = true;
        favorites.clear();
        for (String p : saved.split("\\n")) if (!p.trim().isEmpty()) favorites.add(p.trim());
    }

    private void saveFavorites() {
        StringBuilder b = new StringBuilder();
        for (String p : favorites) b.append(p).append('\n');
        getSharedPreferences("launcher", MODE_PRIVATE).edit().putString("favorites", b.toString()).apply();
    }

    private void buildHome() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setPadding(dp(42), dp(22), dp(42), dp(20));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(66,5,12),Color.rgb(31,2,6),Color.rgb(5,5,7)}));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        greetingView = text("GOOD EVENING",12,true,MUTED);
        greetingView.setLetterSpacing(.22f);
        left.addView(greetingView);
        LinearLayout time = new LinearLayout(this);
        time.setGravity(Gravity.CENTER_VERTICAL);
        clockView = text("--:--",48,false,WHITE);
        dateView = text("",14,false,MUTED);
        time.addView(clockView);
        time.addView(text("  |  ",20,false,Color.rgb(118,87,95)));
        time.addView(dateView);
        left.addView(time);
        header.addView(left,new LinearLayout.LayoutParams(0,dp(92),1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        wifiButton = (TextView) headerButton("Wi-Fi: checking…", this::openWifiSettings);
        actions.addView(wifiButton);
        actions.addView(headerButton("Apps  +", this::showAppManager));
        actions.addView(headerButton("Settings", this::openSettings));
        header.addView(actions);
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(102)));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        renderShelves();
    }

    private void renderShelves() {
        content.removeAllViews();
        List<AppEntry> selected = new ArrayList<>();
        for (String pkg : favorites) {
            AppEntry app = findApp(pkg);
            if (app != null) selected.add(app);
        }
        if (selected.isEmpty()) {
            TextView empty = text("No apps selected. Choose Apps + to add apps.",20,true,WHITE);
            empty.setGravity(Gravity.CENTER);
            content.addView(empty,new LinearLayout.LayoutParams(-1,-1));
            return;
        }
        addShelf("YOUR ENTERTAINMENT",selected.subList(0,Math.min(5,selected.size())));
        if (selected.size() > 5) {
            TextView spacer = text("MORE TO WATCH",18,false,WHITE);
            spacer.setLetterSpacing(.04f);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1,dp(34));
            hp.leftMargin=dp(8); hp.topMargin=dp(12);
            content.addView(spacer,hp);
            addShelf("",selected.subList(5,selected.size()));
        }
    }

    private void addShelf(String heading, List<AppEntry> apps) {
        if (!heading.isEmpty()) {
            TextView h=text(heading,18,false,WHITE); h.setLetterSpacing(.04f);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(34)); p.leftMargin=dp(8);
            content.addView(h,p);
        }
        LinearLayout shelf=new LinearLayout(this);
        shelf.setGravity(Gravity.CENTER_VERTICAL);
        shelf.setPadding(dp(3),dp(5),dp(3),dp(5));
        GradientDrawable tray=new GradientDrawable(); tray.setColor(Color.argb(115,17,15,20));
        tray.setCornerRadius(dp(25)); tray.setStroke(dp(1),Color.argb(90,170,145,155));
        shelf.setBackground(tray);
        for (AppEntry app:apps) shelf.addView(appTile(app),new LinearLayout.LayoutParams(0,-1,1));
        content.addView(shelf,new LinearLayout.LayoutParams(-1,dp(128)));
    }

    private View appTile(AppEntry app) {
        LinearLayout tile=new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL); tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true); tile.setFocusableInTouchMode(true); tile.setClickable(true);
        tile.setPadding(dp(5),dp(5),dp(5),dp(4)); tile.setContentDescription(app.title);
        LinearLayout logo=new LinearLayout(this); logo.setGravity(Gravity.CENTER);
        GradientDrawable bg=new GradientDrawable(); bg.setColor(Color.rgb(247,246,247)); bg.setCornerRadius(dp(12));
        logo.setBackground(bg);
        ImageView image=new ImageView(this); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageDrawable(app.icon);
        logo.addView(image,new LinearLayout.LayoutParams(dp(70),dp(62)));
        tile.addView(logo,new LinearLayout.LayoutParams(dp(112),dp(72)));
        TextView label=text(app.title,11,true,WHITE); label.setGravity(Gravity.CENTER);
        label.setSingleLine(true); label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(25)); lp.topMargin=dp(3);
        tile.addView(label,lp);
        setTileState(tile,false);
        tile.setOnFocusChangeListener((v,f)->setTileState(tile,f));
        tile.setOnClickListener(v->launchApp(app));
        return tile;
    }

    private void setTileState(View tile,boolean focused) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(focused?Color.argb(110,255,255,255):Color.TRANSPARENT);
        bg.setCornerRadius(dp(18)); if(focused) bg.setStroke(dp(2),WHITE);
        tile.setBackground(bg);
        tile.animate().scaleX(focused?1.07f:1f).scaleY(focused?1.07f:1f).setDuration(130).start();
        tile.setElevation(focused?dp(9):0);
    }

    private View headerButton(String label,Runnable action) {
        TextView b=text(label,13,true,WHITE); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(13),0,dp(13),0); b.setFocusable(true); b.setClickable(true);
        b.setBackground(pill(false));
        b.setOnFocusChangeListener((v,f)->b.setBackground(pill(f)));
        b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(46)); p.leftMargin=dp(8);
        b.setLayoutParams(p); return b;
    }

    private GradientDrawable pill(boolean focused) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(focused?Color.rgb(85,65,73):Color.argb(115,90,75,82));
        bg.setCornerRadius(dp(26));
        bg.setStroke(dp(focused?2:1),focused?WHITE:Color.argb(125,190,170,180));
        return bg;
    }

    private void showAppManager() {
        loadApps();
        String[] labels=new String[allApps.size()];
        boolean[] checked=new boolean[allApps.size()];
        for(int i=0;i<allApps.size();i++) {
            AppEntry app=allApps.get(i); labels[i]=app.title;
            checked[i]=favorites.contains(app.packageName);
        }
        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle("Choose apps for Home")
            .setMultiChoiceItems(labels,checked,(d,which,isChecked)->{
                String pkg=allApps.get(which).packageName;
                if(isChecked) {
                    if(!favorites.contains(pkg)) {
                        if(favorites.size()>=MAX_HOME_APPS) {
                            ((AlertDialog)d).getListView().setItemChecked(which,false);
                            Toast.makeText(this,"Home supports up to 10 apps. Unselect one first.",Toast.LENGTH_SHORT).show();
                            return;
                        }
                        favorites.add(pkg);
                    }
                } else favorites.remove(pkg);
            })
            .setPositiveButton("Save",(d,w)->{saveFavorites();renderShelves();})
            .setNegativeButton("Cancel",(d,w)->{loadFavorites();renderShelves();})
            .setNeutralButton("Refresh",(d,w)->{loadApps();showAppManager();})
            .create();
        dialog.show();
    }

    private void launchApp(AppEntry app) {
        Intent intent=new Intent(Intent.ACTION_MAIN);
        for(String category:new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER,Intent.CATEGORY_LAUNCHER}) {
            intent.addCategory(category); intent.setPackage(app.packageName);
            List<ResolveInfo> matches=getPackageManager().queryIntentActivities(intent,0);
            if(!matches.isEmpty()) {
                ResolveInfo ri=matches.get(0);
                intent.setClassName(ri.activityInfo.packageName,ri.activityInfo.name);
                try { startActivity(intent); return; } catch(Exception ignored) { }
            }
            intent.removeCategory(category);
        }
        Toast.makeText(this,app.title+" cannot be opened",Toast.LENGTH_SHORT).show();
    }

    private void requestWifiPermissionIfNeeded() {
        if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},LOCATION_REQUEST);
        else refreshWifiLabel();
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==LOCATION_REQUEST) refreshWifiLabel();
    }

    private void refreshWifiLabel() {
        if(wifiButton==null) return;
        String name="Not connected";
        try {
            if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
                wifiButton.setText("Wi-Fi: allow location");
                return;
            }
            WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
            if(wm!=null && wm.getConnectionInfo()!=null) {
                String ssid=wm.getConnectionInfo().getSSID();
                if(ssid!=null && !ssid.equals("<unknown ssid>") && !ssid.equals("0x")) {
                    name=ssid.replace("\"","").trim();
                } else if(wm.getConnectionInfo().getNetworkId()!=-1) name="Connected";
            }
        } catch(Exception ignored) { name="Wi-Fi"; }
        wifiButton.setText("Wi-Fi: "+name);
    }

    private void openWifiSettings() {
        try { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        catch(Exception e) { openSettings(); }
    }
    private void openSettings() {
        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        catch(Exception e) { Toast.makeText(this,"Settings unavailable",Toast.LENGTH_SHORT).show(); }
    }
    private void updateClock() {
        if(clockView==null) return;
        java.util.Calendar c=java.util.Calendar.getInstance();
        int h=c.get(java.util.Calendar.HOUR_OF_DAY);
        greetingView.setText(h<12?"GOOD MORNING":h<18?"GOOD AFTERNOON":"GOOD EVENING");
        clockView.setText(new SimpleDateFormat("h:mm",Locale.getDefault()).format(new Date()));
        dateView.setText(new SimpleDateFormat("EEEE  d MMMM",Locale.getDefault()).format(new Date()).toUpperCase(Locale.getDefault()));
    }
    private TextView text(String value,int size,boolean bold,int color) {
        TextView v=new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return v;
    }
    private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+.5f); }
}