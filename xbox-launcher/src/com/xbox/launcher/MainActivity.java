package com.xbox.launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;

public class MainActivity extends Activity {

    // Layout designed at 1920x1080 and scaled to TV's real UI size by px()
    private static final int MARGIN = 96;
    private static final int GAP = 36;
    private static final int RADIUS = 28;
    private static final int FOCUS_MS = 200;
    private static final int RADIUS_UP = 12;
    private static final Interpolator FOCUS_EASE = new DecelerateInterpolator(1.8f);

    // Row positions (y coordinates at 1920x1080)
    private static final int HERO_TOP = 180;
    private static final int HERO_HEIGHT = 320;
    private static final int ROW1_TOP = 560;
    private static final int ROW_STEP = 240;
    private static final int ROW_HEIGHT = 200;
    private static final int ICON_TOP = 60;
    private static final int ICON_BUTTON = 56;
    private static final int ICON_SIZE = 36;
    private static final int ICON_GAP = 16;

    // Per row item counts
    private static final int HERO_PER_ROW = 1;
    private static final int ROW_PER_ROW = 6;

    // Settings shortcuts
    private static final String QUICK = "quick:";
    private static final String[] QUICK_NAMES = {"bluetooth", "sound", "picture"};
    private static final String[] QUICK_LABELS = {"Bluetooth", "Sound", "Picture"};
    private static final int[][] QUICK_ICONS = {LineIcon.BLUETOOTH, LineIcon.SOUND, LineIcon.PICTURE};
    private static final String NETWORK = "network";
    private static final int OFFLINE = 0, ETHERNET = 4;

    // Input presets
    private static final String[] INPUT_PRESETS = {"TV", "PlayStation", "Xbox", "Switch", "Laptop", "PC", "Blu-ray", "Soundbar"};

    // Preferences keys
    private static final String PREFS = "xbox_config";
    private static final String PREF_APPS = "apps";
    private static final String PREF_QUICK = "quick";
    private static final String PREF_CLOCK = "clock";
    private static final String PREF_WALLPAPER = "wallpaper";
    private static final String PREF_INPUT_NAMES = "inputnames";
    private static final String PREF_HIDDEN_INPUTS = "hiddeninputs";

    // Wallpapers: Xbox-style dark gradients with green accent
    private static final String[] WALLPAPER_NAMES = {"Xbox Dark", "Midnight Green", "Graphite", "Ocean Deep", "Forest", "Ember", "Sunset", "Aurora"};
    private static final int[][] WALLPAPERS = {
        {0xFF0A0A0A, 0xFF0D0D0D, 0xFF080808, 0x30107C10, 0x20004400},      // Xbox Dark
        {0xFF081408, 0xFF050D05, 0xFF020802, 0x38107C10, 0x2E005500},      // Midnight Green
        {0xFF121212, 0xFF0A0A0A, 0xFF060606, 0x1CFFFFFF, 0x16888888},      // Graphite
        {0xFF051018, 0xFF030810, 0xFF010408, 0x340088CC, 0x2E004488},      // Ocean Deep
        {0xFF081408, 0xFF040A04, 0xFF020602, 0x30107C10, 0x28005500},      // Forest
        {0xFF1A0A08, 0xFF0D0504, 0xFF060302, 0x40CC4400, 0x32882200},      // Ember
        {0xFF1A1008, 0xFF0D0804, 0xFF060402, 0x38FF8800, 0x2EAA5500},      // Sunset
        {0xFF081018, 0xFF040810, 0xFF020408, 0x3800CCFF, 0x2E0088AA},      // Aurora
    };

    private static final String PLAY_STORE = "com.android.vending";
    private static final String SETTINGS = "settings";
    private static final String ADD = "add";
    private static final String[] EDIT_ITEMS = {"Move", "Replace", "Remove from home", "Uninstall"};
    private static final String[] EDIT_ITEMS_SYSTEM = {"Move", "Replace", "Remove from home", "App info"};
    private static final String[] SETTINGS_ITEMS = {"Wallpaper", "Brightness", "TV settings"};
    private static final String[] TV_DISPLAY_SOUND = {"com.android.tv.settings",
            "com.android.tv.settings.device.displaysound.DisplaySoundActivity"};
    private static final String TCL_SHOW_WINDOW = "com.tcl.settings.SHOW_WINDOW";

    private float scale = 1f;
    private static Typeface regular, semibold;

    private ScrollView scroller;
    private FrameLayout root;
    private int heroW, heroH, rowW, rowH, gridTop;
    private final List<View> heroTiles = new ArrayList<>();
    private final List<View> rowTiles = new ArrayList<>();
    private final Map<View, ValueAnimator> lifts = new WeakHashMap<>();
    private boolean dirty = true;
    private java.util.Locale shownLocale;
    private String focusedKey;
    private final List<String> heroApps = new ArrayList<>();
    private final List<List<String>> rowApps = new ArrayList<>(); // Each row's apps
    private final List<String> rowTitles = new ArrayList<>();
    private String movingKey;
    private TextView moveHint;
    private boolean longPressed;
    private String okDownKey;

    // Network
    private ImageView netIcon;
    private int netState = -1;
    private final ConnectivityManager.NetworkCallback networkChanged = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { runOnUiThread(MainActivity.this::refreshNetwork); }
        @Override public void onLost(Network n) { runOnUiThread(MainActivity.this::refreshNetwork); }
        @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) {
            runOnUiThread(MainActivity.this::refreshNetwork);
        }
    };

    // Package changes
    private final BroadcastReceiver packagesChanged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            dirty = true;
            refreshApps();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        saveConfig(getIntent());
        loadFonts();
        scale = getResources().getDisplayMetrics().widthPixels / 1920f;
        showWallpaper(wallpaper());

        scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroller.setClipChildren(false);
        root = new FrameLayout(this);
        root.setClipChildren(false);
        scroller.addView(root, new FrameLayout.LayoutParams(-1, -2));

        // Top bar: clock + date
        LinearLayout clockRow = new LinearLayout(this);
        clockRow.setOrientation(LinearLayout.VERTICAL);
        shownLocale = java.util.Locale.getDefault();
        String day = Strings.datePattern();
        TextClock date = clock(day, day, px(28), 0xA8FFFFFF, regular);
        String clockPref = prefs().getString(PREF_CLOCK, null);
        TextClock time = clock("24".equals(clockPref) ? "H:mm" : "h:mm",
                "12".equals(clockPref) ? "h:mm" : "H:mm", px(160), Color.WHITE, semibold);
        time.setLetterSpacing(-0.028f);
        time.setFontFeatureSettings("tnum");
        time.setIncludeFontPadding(false);
        clockRow.addView(date, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = px(-16);
        clockRow.addView(time, tp);
        root.addView(clockRow, at(px(MARGIN), px(40), -2, -2));

        // Move hint
        moveHint = text(px(22), 0xA8FFFFFF, regular);
        moveHint.setText(Strings.t("Use arrows to move, then press OK"));
        moveHint.setVisibility(View.GONE);
        root.addView(moveHint, at(px(MARGIN), px(ROW1_TOP - 60), -2, -2));

        setContentView(scroller);

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(packagesChanged, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(packagesChanged, f);

        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) try {
            if (android.os.Build.VERSION.SDK_INT >= 24) cm.registerDefaultNetworkCallback(networkChanged);
            else cm.registerNetworkCallback(new NetworkRequest.Builder().build(), networkChanged);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(packagesChanged);
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) try { cm.unregisterNetworkCallback(networkChanged); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        boolean clock = intent != null && intent.hasExtra("clock");
        if (saveConfig(intent)) {
            if (clock) recreate();
            else buildAllRows();
        }
    }

    private boolean saveConfig(Intent intent) {
        String apps = intent == null ? null : intent.getStringExtra("apps");
        String quick = intent == null ? null : intent.getStringExtra("quick");
        String clock = intent == null ? null : intent.getStringExtra("clock");
        if (apps == null && quick == null && clock == null) return false;
        SharedPreferences prefs = getSharedPreferences(PREFS, 0);
        String stamp = intent.getStringExtra("stamp");
        if (stamp != null && stamp.equals(prefs.getString("stamp", null))) return false;
        SharedPreferences.Editor e = prefs.edit();
        if (stamp != null) e.putString("stamp", stamp);
        if (apps != null) {
            apps = apps.trim();
            if (apps.isEmpty() || apps.equalsIgnoreCase("auto")) e.remove(PREF_APPS);
            else e.putString(PREF_APPS, apps);
        }
        if (quick != null) {
            quick = quick.trim();
            if (quick.isEmpty() || quick.equalsIgnoreCase("none")) e.remove(PREF_QUICK);
            else e.putString(PREF_QUICK, quick);
        }
        if (clock != null) {
            clock = clock.trim();
            if (clock.isEmpty() || clock.equalsIgnoreCase("auto")) e.remove(PREF_CLOCK);
            else e.putString(PREF_CLOCK, clock);
        }
        e.apply();
        dirty = true;
        return true;
    }

    private List<String> getSavedApps(PackageManager pm) {
        List<String> out = new ArrayList<>();
        String saved = getSharedPreferences(PREFS, 0).getString(PREF_APPS, null);
        String[] wanted = saved != null ? saved.split("[,\\s]+") : Apps.LIST;
        for (String p : wanted) if (!p.isEmpty() && !out.contains(p) && launchIntent(pm, p) != null) out.add(p);
        if (saved == null) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                if (out.size() >= 20) break;
                String p = ri.activityInfo.packageName;
                int flags = ri.activityInfo.applicationInfo.flags;
                boolean stockSystem = (flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        && (flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0;
                if (stockSystem || out.contains(p) || p.equals(getPackageName())) continue;
                out.add(p);
            }
        }
        return out;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dirty) {
            dirty = false;
            buildAllRows();
        }
        refreshNetwork();
        View f = getCurrentFocus();
        if (f == null && !heroTiles.isEmpty()) heroTiles.get(0).requestFocus();
        else if (f == null && !rowTiles.isEmpty()) rowTiles.get(0).requestFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) refreshApps();
        else okDownKey = null;
    }

    private void refreshApps() {
        if (!dirty || !hasWindowFocus() || movingKey != null) return;
        dirty = false;
        buildAllRows();
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        if (!java.util.Locale.getDefault().equals(shownLocale)) recreate();
    }

    @Override
    public void onBackPressed() { /* home screen: nothing to go back to */ }

    @Override
    public boolean onKeyLongPress(int code, KeyEvent ev) {
        return super.onKeyLongPress(code, ev);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent ev) {
        return super.onKeyUp(code, ev);
    }

    // Build all rows: hero + category rows
    private void buildAllRows() {
        String want = focusedKey;
        int wantHeroIdx = heroApps.indexOf(want);
        int wantRowIdx = -1, wantColIdx = -1;
        for (int r = 0; r < rowApps.size(); r++) {
            int idx = rowApps.get(r).indexOf(want);
            if (idx >= 0) { wantRowIdx = r; wantColIdx = idx; break; }
        }

        root.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        for (View t : heroTiles) {
            View wrap = (View) t.getParent();
            ((ViewGroup) wrap.getParent()).removeView(wrap);
        }
        heroTiles.clear();
        heroApps.clear();
        for (View t : rowTiles) {
            View wrap = (View) t.getParent();
            ((ViewGroup) wrap.getParent()).removeView(wrap);
        }
        rowTiles.clear();
        rowApps.clear();
        rowTitles.clear();
        movingKey = null;
        moveHint.setVisibility(View.GONE);

        PackageManager pm = getPackageManager();
        int m = px(MARGIN), g = px(GAP);
        int screenW = getResources().getDisplayMetrics().widthPixels;

        // Hero tile dimensions (16:9)
        heroW = screenW - 2 * m;
        heroH = heroW * 9 / 16;
        if (heroH > px(HERO_HEIGHT)) { heroH = px(HERO_HEIGHT); heroW = heroH * 16 / 9; }

        // Row tile dimensions
        rowW = (screenW - 2 * m - g * (ROW_PER_ROW - 1)) / ROW_PER_ROW;
        rowH = rowW * 9 / 16;
        if (rowH > px(ROW_HEIGHT)) { rowH = px(ROW_HEIGHT); rowW = rowH * 16 / 9; }

        // Get all launchable apps
        List<String> allApps = getSavedApps(pm);
        List<String> launchable = new ArrayList<>();
        for (String pkg : allApps) if (launchIntent(pm, pkg) != null) launchable.add(pkg);

        // Build rows: Hero (first app), then categorized rows
        if (!launchable.isEmpty()) {
            // Hero: first app
            String heroPkg = launchable.get(0);
            heroApps.add(heroPkg);
            Drawable banner = getBanner(pm, heroPkg);
            String label = getLabel(pm, heroPkg);
            Drawable icon = banner == null ? getIcon(pm, heroPkg) : null;
            addHeroTile(heroPkg, label, banner, icon, m, px(HERO_TOP), heroW, heroH);
        }

        // Categorize remaining apps
        Map<String, List<String>> categorized = categorizeApps(pm, launchable.subList(1, launchable.size()));
        String[] categoryOrder = {"Games", "Apps", "Recent"};
        for (String cat : categoryOrder) {
            List<String> apps = categorized.get(cat);
            if (apps != null && !apps.isEmpty()) {
                rowTitles.add(Strings.t(cat));
                rowApps.add(apps);
            }
        }

        // HDMI inputs row
        List<TvInputInfo> inputs = hdmiInputs();
        if (!inputs.isEmpty()) {
            List<String> inputIds = new ArrayList<>();
            for (TvInputInfo in : inputs) inputIds.add(in.getId());
            rowTitles.add(Strings.t("Inputs"));
            rowApps.add(inputIds);
        }

        // Build each row
        int rowCount = rowApps.size();
        gridTop = px(ROW1_TOP);
        int bottomMost = gridTop;
        for (int r = 0; r < rowCount; r++) {
            int y = gridTop + r * px(ROW_STEP);
            List<String> apps = rowApps.get(r);
            for (int i = 0; i < apps.size(); i++) {
                String key = apps.get(i);
                int x = m + (i % ROW_PER_ROW) * (rowW + g);
                if (isInput(key)) {
                    TvInputInfo in = inputById(key);
                    addRowTile(key, in != null ? inputLabel(in) : key, null, LineIcon.HDMI, null, x, y, rowW, rowH);
                } else {
                    Drawable banner = getBanner(pm, key);
                    String label = getLabel(pm, key);
                    Drawable icon = banner == null ? getIcon(pm, key) : null;
                    addRowTile(key, label, banner, null, icon, x, y, rowW, rowH);
                }
            }
            bottomMost = Math.max(bottomMost, y + rowH);
        }

        // Bottom row: Store, Settings, Add app
        int bottomY = bottomMost + px(ROW_STEP);
        int col = 0;
        boolean store = launchIntent(pm, PLAY_STORE) != null;
        if (store) {
            addRowTile(PLAY_STORE, "Store", null, LineIcon.PLAY, null, m + col++ * (rowW + g), bottomY, rowW, rowH);
        }
        addRowTile(SETTINGS, Strings.t("Settings"), null, LineIcon.SETTINGS, null, m + col++ * (rowW + g), bottomY, rowW, rowH);
        addRowTile(ADD, Strings.t("Add app"), null, LineIcon.PLUS, null, m + col * (rowW + g), bottomY, rowW, rowH);

        root.setMinimumHeight(bottomY + rowH + px(MARGIN));

        // Top-right icons: quick settings + network
        List<Integer> quick = quickList();
        int ib = px(ICON_BUTTON), ig = px(ICON_GAP);
        int qx = screenW - m + (ib - px(ICON_SIZE)) / 2 - (quick.size() + 1) * ib - quick.size() * ig;
        for (int q : quick) {
            addIcon(QUICK + QUICK_NAMES[q], Strings.t(QUICK_LABELS[q]), new LineIcon(QUICK_ICONS[q]), qx);
            qx += ib + ig;
        }
        netIcon = addIcon(NETWORK, Strings.t("Network"), null, qx);
        netState = -1;
        refreshNetwork();

        root.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);

        // Restore focus
        View restore = null;
        if (wantHeroIdx >= 0 && wantHeroIdx < heroTiles.size()) restore = heroTiles.get(wantHeroIdx);
        else if (wantRowIdx >= 0 && wantColIdx >= 0 && wantColIdx < rowTiles.size()) {
            // Find the right tile in rowTiles
            int tileIndex = 0;
            for (int r = 0; r < wantRowIdx; r++) tileIndex += rowApps.get(r).size();
            tileIndex += wantColIdx;
            if (tileIndex < rowTiles.size()) restore = rowTiles.get(tileIndex);
        }
        if (restore == null && !heroTiles.isEmpty()) restore = heroTiles.get(0);
        else if (restore == null && !rowTiles.isEmpty()) restore = rowTiles.get(0);
        if (restore != null) restore.requestFocus();
    }

    // Categorize apps into Games, Apps, Recent
    private Map<String, List<String>> categorizeApps(PackageManager pm, List<String> apps) {
        Map<String, List<String>> out = new HashMap<>();
        out.put("Games", new ArrayList<>());
        out.put("Apps", new ArrayList<>());
        out.put("Recent", new ArrayList<>());
        // Simple heuristic: check if app has game category or known game packages
        Set<String> knownGames = new HashSet<>(Arrays.asList(
                "com.netflix.ninja", "com.disney.disneyplus", "com.amazon.aiv", "com.google.android.youtube.tv",
                "com.hulu.livingroomplus", "com.slingtv.sling", "tv.twitch.android.app",
                "com.xbox.xboxapp", "com.sony.snei.psapp", "com.nintendo.znca",
                "com.steam.steamlink", "com.valvesoftware.steamlink",
                "com.google.android.play.games", "com.nvidia.tegrazone3"
        ));
        for (String pkg : apps) {
            if (knownGames.contains(pkg) || isGame(pm, pkg)) {
                out.get("Games").add(pkg);
            } else {
                out.get("Apps").add(pkg);
            }
        }
        // Recent: last 4 used (for now just first 4 of Games+Apps)
        List<String> all = new ArrayList<>(out.get("Games"));
        all.addAll(out.get("Apps"));
        for (int i = 0; i < Math.min(4, all.size()); i++) {
            out.get("Recent").add(all.get(i));
        }
        return out;
    }

    private boolean isGame(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            // Check if it's categorized as game
            return (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
        } catch (Exception e) { return false; }
    }

    private Drawable getBanner(PackageManager pm, String pkg) {
        try {
            Intent li = launchIntent(pm, pkg);
            if (li != null) {
                Drawable banner = pm.getActivityBanner(li);
                if (banner == null) banner = pm.getApplicationBanner(pkg);
                return banner;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private Drawable getIcon(PackageManager pm, String pkg) {
        try { return pm.getApplicationIcon(pkg); } catch (Exception ignored) {}
        return null;
    }

    private String getLabel(PackageManager pm, String pkg) {
        try { return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); } catch (Exception ignored) {}
        return pkg;
    }

    private void addHeroTile(final String key, String label, Drawable banner, Drawable appIcon,
                             int x, int y, int w, int h) {
        FrameLayout card = new FrameLayout(this);
        final GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(RADIUS));
        if (banner != null) {
            bg.setColor(0xFF121212);
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(fit(banner, w, h));
            card.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            bg.setColor(0xFF1A1A1A);
            bg.setStroke(Math.max(1, px(2)), 0x33107C10);
            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(Gravity.CENTER);
            ImageView iv = new ImageView(this);
            int size = px(80);
            if (appIcon != null) iv.setImageDrawable(fit(appIcon, size, size));
            inner.addView(iv, new LinearLayout.LayoutParams(size, size));
            TextView t = text(px(28), 0xFFFFFFFF, semibold);
            t.setText(label);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setPadding(px(20), 0, px(20), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = px(16);
            inner.addView(t, lp);
            card.addView(inner, new FrameLayout.LayoutParams(-1, -1));
        }
        card.setBackground(bg);
        card.setClipToOutline(true);
        card.setFocusable(true);
        card.setTag(key);

        final TextView caption = banner != null ? text(px(28), Color.WHITE, semibold) : null;
        if (caption != null) {
            caption.setText(label);
            caption.setGravity(Gravity.CENTER_HORIZONTAL);
            caption.setVisibility(View.INVISIBLE);
        }

        final boolean glass = banner == null;
        card.setOnFocusChangeListener((v, has) -> {
            if (has) focusedKey = key;
            lift(v, bg, has, glass ? 0xFF1A1A1A : 0xFF121212, glass ? 0xFF1E1E1E : 0xFF1A1A1A,
                    px(RADIUS), px(RADIUS + RADIUS_UP));
            if (caption != null) {
                caption.animate().cancel();
                if (has) {
                    caption.setVisibility(View.VISIBLE);
                    caption.setAlpha(0f);
                    caption.animate().alpha(1f).setDuration(FOCUS_MS).setInterpolator(FOCUS_EASE).start();
                } else {
                    caption.animate().alpha(0f).setDuration(FOCUS_MS / 2).withEndAction(
                            () -> caption.setVisibility(View.INVISIBLE)).start();
                }
            }
        });

        card.setOnClickListener(v -> open(key));
        final boolean editable = heroApps.contains(key) || isRowApp(key);
        card.setOnLongClickListener(v -> { if (editable) { showEditMenu(key); return true; } return false; });

        final Runnable menu = editable ? () -> showEditMenu(key)
                : isInput(key) ? () -> showInputMenu(key)
                : ADD.equals(key) && !hiddenInputs().isEmpty() ? this::showHiddenInputs : null;
        card.setOnKeyListener((v, code, ev) -> {
            boolean ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;
            if (key.equals(movingKey)) return moveKey(key, code, ok, down);
            if (menu != null && code == KeyEvent.KEYCODE_MENU) {
                if (!down) menu.run();
                return true;
            }
            if (!ok) return false;
            if (down) {
                if (ev.getRepeatCount() == 0) {
                    longPressed = false;
                    okDownKey = key;
                } else if (menu != null && !longPressed && (ev.isLongPress()
                        || ev.getEventTime() - ev.getDownTime() >= ViewConfiguration.getLongPressTimeout())) {
                    longPressed = true;
                    menu.run();
                }
            } else {
                boolean pressed = key.equals(okDownKey) && !ev.isCanceled();
                okDownKey = null;
                if (pressed && !longPressed) open(key);
            }
            return true;
        });

        FrameLayout wrap = new FrameLayout(this);
        wrap.setClipChildren(false);
        wrap.addView(card, new FrameLayout.LayoutParams(w, h));
        if (caption != null) {
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(w, -2);
            cp.topMargin = h + px(22);
            wrap.addView(caption, cp);
        }
        root.addView(wrap, at(x, y, w, -2));
        heroTiles.add(card);
    }

    private void addRowTile(final String key, String label, Drawable banner, int[] lineIcon, Drawable appIcon,
                            int x, int y, int w, int h) {
        FrameLayout card = new FrameLayout(this);
        final GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(RADIUS));
        if (banner != null) {
            bg.setColor(0xFF121212);
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(fit(banner, w, h));
            card.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            bg.setColor(0xFF1A1A1A);
            bg.setStroke(Math.max(1, px(2)), 0x33107C10);
            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(Gravity.CENTER);
            ImageView iv = new ImageView(this);
            int size = lineIcon != null ? px(48) : px(64);
            if (lineIcon != null) iv.setImageDrawable(new LineIcon(lineIcon));
            else if (appIcon != null) iv.setImageDrawable(fit(appIcon, size, size));
            inner.addView(iv, new LinearLayout.LayoutParams(size, size));
            TextView t = text(px(22), 0xE0FFFFFF, regular);
            t.setText(label);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setPadding(px(12), 0, px(12), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = px(10);
            inner.addView(t, lp);
            card.addView(inner, new FrameLayout.LayoutParams(-1, -1));
        }
        card.setBackground(bg);
        card.setClipToOutline(true);
        card.setFocusable(true);
        card.setTag(key);

        final TextView caption = banner != null ? text(px(22), Color.WHITE, regular) : null;
        if (caption != null) {
            caption.setText(label);
            caption.setGravity(Gravity.CENTER_HORIZONTAL);
            caption.setVisibility(View.INVISIBLE);
        }

        final boolean glass = banner == null;
        card.setOnFocusChangeListener((v, has) -> {
            if (has) focusedKey = key;
            lift(v, bg, has, glass ? 0xFF1A1A1A : 0xFF121212, glass ? 0xFF1E1E1E : 0xFF1A1A1A,
                    px(RADIUS), px(RADIUS + RADIUS_UP));
            if (caption != null) {
                caption.animate().cancel();
                if (has) {
                    caption.setVisibility(View.VISIBLE);
                    caption.setAlpha(0f);
                    caption.animate().alpha(1f).setDuration(FOCUS_MS).setInterpolator(FOCUS_EASE).start();
                } else {
                    caption.animate().alpha(0f).setDuration(FOCUS_MS / 2).withEndAction(
                            () -> caption.setVisibility(View.INVISIBLE)).start();
                }
            }
        });

        final boolean editable = isRowApp(key);
        card.setOnClickListener(v -> open(key));
        card.setOnLongClickListener(v -> { if (editable) { showEditMenu(key); return true; } return false; });

        final Runnable menu = editable ? () -> showEditMenu(key)
                : isInput(key) ? () -> showInputMenu(key)
                : ADD.equals(key) && !hiddenInputs().isEmpty() ? this::showHiddenInputs : null;
        card.setOnKeyListener((v, code, ev) -> {
            boolean ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;
            if (key.equals(movingKey)) return moveKey(key, code, ok, down);
            if (menu != null && code == KeyEvent.KEYCODE_MENU) {
                if (!down) menu.run();
                return true;
            }
            if (!ok) return false;
            if (down) {
                if (ev.getRepeatCount() == 0) {
                    longPressed = false;
                    okDownKey = key;
                } else if (menu != null && !longPressed && (ev.isLongPress()
                        || ev.getEventTime() - ev.getDownTime() >= ViewConfiguration.getLongPressTimeout())) {
                    longPressed = true;
                    menu.run();
                }
            } else {
                boolean pressed = key.equals(okDownKey) && !ev.isCanceled();
                okDownKey = null;
                if (pressed && !longPressed) open(key);
            }
            return true;
        });

        FrameLayout wrap = new FrameLayout(this);
        wrap.setClipChildren(false);
        wrap.addView(card, new FrameLayout.LayoutParams(w, h));
        if (caption != null) {
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(w, -2);
            cp.topMargin = h + px(18);
            wrap.addView(caption, cp);
        }
        root.addView(wrap, at(x, y, w, -2));
        rowTiles.add(card);
    }

    private boolean isRowApp(String key) {
        for (List<String> row : rowApps) if (row.contains(key)) return true;
        return false;
    }

    private void lift(View v, GradientDrawable bg, boolean has, int restColor, int focusColor,
                      int restRadius, int focusRadius) {
        v.animate().cancel();
        v.animate().scaleX(has ? 1.08f : 1f).scaleY(has ? 1.08f : 1f).translationZ(has ? px(28) : 0)
                .setDuration(FOCUS_MS).setInterpolator(FOCUS_EASE).withLayer().start();
        tween(v, bg, has, restColor, focusColor, restRadius, focusRadius);
    }

    private void tween(View v, GradientDrawable bg, boolean has, int restColor, int focusColor,
                       int restRadius, int focusRadius) {
        if (bg == null) return;
        ValueAnimator old = lifts.remove(v);
        if (old != null) old.cancel();
        final int from = has ? restColor : focusColor, to = has ? focusColor : restColor;
        final int r0 = has ? restRadius : focusRadius, r1 = has ? focusRadius : restRadius;
        if (from == to && r0 == r1) return;
        final ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(FOCUS_MS);
        a.setInterpolator(FOCUS_EASE);
        a.addUpdateListener(an -> {
            float t = (float) an.getAnimatedValue();
            if (from != to) bg.setColor(blend(from, to, t));
            if (r0 != r1) bg.setCornerRadius(r0 + (r1 - r0) * t);
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator an) { if (lifts.get(v) == a) lifts.remove(v); }
        });
        lifts.put(v, a);
        a.start();
    }

    private static int blend(int from, int to, float t) {
        return (channel(from, to, 24, t) << 24) | (channel(from, to, 16, t) << 16)
                | (channel(from, to, 8, t) << 8) | channel(from, to, 0, t);
    }

    private static int channel(int from, int to, int shift, float t) {
        int a = (from >>> shift) & 0xFF, b = (to >>> shift) & 0xFF;
        return Math.round(a + (b - a) * t);
    }

    private ImageView addIcon(final String key, String label, Drawable icon, int x) {
        int b = px(ICON_BUTTON), size = px(ICON_SIZE);
        FrameLayout card = new FrameLayout(this);
        final GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.TRANSPARENT);
        card.setBackground(bg);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon);
        card.addView(iv, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        card.setFocusable(true);
        card.setTag(key);
        card.setContentDescription(label);
        card.setOnFocusChangeListener((v, has) -> {
            if (has) focusedKey = key;
            lift(v, bg, has, Color.TRANSPARENT, 0x38FFFFFF, 0, 0);
        });
        card.setOnClickListener(v -> open(key));
        FrameLayout wrap = new FrameLayout(this);
        wrap.setClipChildren(false);
        wrap.addView(card, new FrameLayout.LayoutParams(b, b));
        root.addView(wrap, at(x, px(ICON_TOP), b, b));
        return iv;
    }

    private void open(String key) {
        if (ADD.equals(key)) {
            showAddMenu(-1);
            return;
        } else if (SETTINGS.equals(key)) {
            List<String> list = new ArrayList<>(Arrays.asList(SETTINGS_ITEMS));
            if (isBox(this)) list.remove("Brightness");
            final String[] items = list.toArray(new String[0]);
            dropdown(tile(key), items, which -> {
                if ("Wallpaper".equals(items[which])) showWallpapers();
                else if ("Brightness".equals(items[which])) openBrightness();
                else openTvSettings();
            });
            return;
        } else if (isInput(key)) {
            openInput(key);
            return;
        } else if (NETWORK.equals(key)) {
            openNetworkSettings();
            return;
        } else if (key.startsWith(QUICK)) {
            openQuick(key.substring(QUICK.length()));
            return;
        } else {
            Intent i = launchIntent(getPackageManager(), key);
            if (i == null) return;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(i); } catch (Exception ignored) {}
        }
    }

    // HDMI input handling (from tv-detox)
    private static final String[][] LIVE_TV = {{"com.android.tv", "com.android.tv.MainActivity"},
            {"com.droidlogic.android.tv", "com.android.tv.TvActivity"}};
    private static final String INPUT_PLAYER = "com.google.android.tv.inputplayer";

    private void openInput(String id) {
        Intent view = new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(id));
        List<Intent> tries = new ArrayList<>();
        ResolveInfo def = getPackageManager().resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY);
        if (def != null && def.activityInfo != null && INPUT_PLAYER.equals(def.activityInfo.packageName))
            tries.add(new Intent(view).setClassName(INPUT_PLAYER, def.activityInfo.name));
        for (String[] live : LIVE_TV) {
            Intent t = new Intent(view).setClassName(live[0], live[1]);
            if (t.resolveActivity(getPackageManager()) != null) tries.add(t);
        }
        tries.add(view);
        for (Intent t : tries) {
            t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(t); return; } catch (Exception ignored) {}
        }
    }

    private List<Integer> quickList() {
        List<Integer> out = new ArrayList<>();
        String saved = getSharedPreferences(PREFS, 0).getString(PREF_QUICK, null);
        if (saved == null) return out;
        for (String name : saved.split("[,\\s]+")) {
            int q = Arrays.asList(QUICK_NAMES).indexOf(name.toLowerCase(java.util.Locale.ROOT));
            if (q < 0 || out.contains(q) || quickIntents(QUICK_NAMES[q]).isEmpty()) continue;
            out.add(q);
        }
        return out;
    }

    private int networkState() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return OFFLINE;
        try {
            int rssi = Integer.MIN_VALUE;
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
                if (c == null) return OFFLINE;
                if (!c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return ETHERNET;
                if (android.os.Build.VERSION.SDK_INT >= 29) rssi = c.getSignalStrength();
            } else {
                android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
                if (ni == null || !ni.isConnected()) return OFFLINE;
                if (ni.getType() != ConnectivityManager.TYPE_WIFI) return ETHERNET;
            }
            if (rssi == Integer.MIN_VALUE) {
                WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                if (wm != null && wm.getConnectionInfo() != null) rssi = wm.getConnectionInfo().getRssi();
            }
            return 1 + WifiManager.calculateSignalLevel(rssi, 3);
        } catch (Exception e) { return OFFLINE; }
    }

    private void refreshNetwork() {
        if (netIcon == null) return;
        int state = networkState();
        if (state == netState) return;
        netState = state;
        if (state == ETHERNET) {
            netIcon.setImageDrawable(new LineIcon(LineIcon.ETHERNET, LineIcon.XBOX_GREEN));
        } else {
            LineIcon fan = new LineIcon(LineIcon.WIFI, 0x47FFFFFF);
            int[] top = state == OFFLINE ? LineIcon.SLASH : state == 1 ? LineIcon.WIFI_1
                    : state == 2 ? LineIcon.WIFI_2 : LineIcon.WIFI;
            netIcon.setImageDrawable(new LayerDrawable(new Drawable[] {fan, new LineIcon(top, LineIcon.XBOX_GREEN)}));
        }
        ((View) netIcon.getParent()).setContentDescription(
                state == OFFLINE ? Strings.t("Offline") : state == ETHERNET ? "Ethernet" : "Wi-Fi");
    }

    private void openNetworkSettings() {
        for (String a : new String[] {Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS,
                Settings.ACTION_SETTINGS}) {
            try { startActivity(new Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
            catch (Exception ignored) {}
        }
    }

    private List<Intent> quickIntents(String name) {
        List<Intent> all = new ArrayList<>();
        String tclType = name.equals("sound") ? "SoundPreset" : name.equals("picture") ? "picture" : null;
        if (tclType != null)
            for (String pkg : new String[] {"com.tcl.settings", "com.android.tv.settings"})
                all.add(new Intent(TCL_SHOW_WINDOW).setClassName(pkg, "com.tcl.settings.ShowWindowService")
                        .putExtra("Type", tclType));
        switch (name) {
            case "bluetooth":
                all.add(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                all.add(new Intent("com.google.android.intent.action.CONNECT_INPUT"));
                break;
            case "sound": all.add(new Intent(Settings.ACTION_SOUND_SETTINGS)); break;
            case "picture": all.add(new Intent(Settings.ACTION_DISPLAY_SETTINGS)); break;
        }
        PackageManager pm = getPackageManager();
        List<Intent> out = new ArrayList<>();
        for (Intent i : all) {
            boolean service = TCL_SHOW_WINDOW.equals(i.getAction());
            if (service ? pm.resolveService(i, 0) != null : i.resolveActivity(pm) != null) out.add(i);
        }
        return out;
    }

    private boolean openQuick(String name) {
        for (Intent i : quickIntents(name)) {
            try {
                if (TCL_SHOW_WINDOW.equals(i.getAction())) startService(i);
                else startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    private void openBrightness() {
        if (openQuick("picture")) return;
        Intent i = new Intent().setClassName(TV_DISPLAY_SOUND[0], TV_DISPLAY_SOUND[1]);
        if (i.resolveActivity(getPackageManager()) != null) {
            try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
            catch (Exception ignored) {}
        }
        openTvSettings();
    }

    private void openTvSettings() {
        try { startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception ignored) {}
    }

    interface Pick { void at(int which); }
    interface Icon { Drawable at(int which) throws Exception; }

    private void panel(String title, List<String> labels, Pick pick) {
        panel(title, labels, null, 0, -1, null, pick);
    }

    private void panel(String title, final List<String> labels, final Icon icon, final int size,
                       final int selected, final Pick preview, final Pick pick) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(48), px(92), px(48), px(48));

        TextView head = text(px(40), Color.WHITE, semibold);
        head.setText(title);
        head.setSingleLine(true);
        head.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.setPadding(px(24), 0, px(24), 0);
        box.addView(head);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        GradientDrawable focus = new GradientDrawable();
        focus.setCornerRadius(px(RADIUS));
        focus.setColor(0x38107C10);
        list.setSelector(focus);
        final Drawable[] icons = new Drawable[labels.size()];
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return labels.size(); }
            @Override public Object getItem(int pos) { return labels.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                TextView t = convert != null ? (TextView) convert : text(px(30), 0xE6FFFFFF, regular);
                t.setText(labels.get(pos));
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setGravity(Gravity.CENTER_VERTICAL);
                t.setMinHeight(px(88));
                t.setPadding(px(24), 0, px(24), 0);
                if (icon != null && icons[pos] == null) {
                    try { icons[pos] = icon.at(pos); }
                    catch (Exception e) { icons[pos] = new ColorDrawable(Color.TRANSPARENT); }
                    icons[pos].setBounds(0, 0, size, size);
                }
                t.setCompoundDrawablesRelative(icons[pos], null, null, null);
                t.setCompoundDrawablePadding(px(24));
                return t;
            }
        });
        list.setOnItemClickListener((parent, v, pos, id) -> {
            d.dismiss();
            pick.at(pos);
        });
        if (preview != null) {
            list.setSelection(selected);
            list.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                    preview.at(pos);
                }
                @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
            });
            d.setOnCancelListener(x -> preview.at(selected));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.topMargin = px(36);
        box.addView(list, lp);

        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(preview != null ? 0xFF0A0A0A : 0xF70A0A0A));
        w.setLayout(px(640), -1);
        w.setGravity(Gravity.END);
        w.setDimAmount(preview != null ? 0f : 0.5f);
        d.show();
    }

    private void dropdown(View anchor, String[] items, final Pick pick) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = px(10), rowH = px(64);
        box.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(RADIUS));
        bg.setColor(0xFF1A1A1A);
        bg.setStroke(Math.max(1, px(2)), 0x33107C10);
        box.setBackground(bg);
        float widest = 0;
        for (int i = 0; i < items.length; i++) {
            final int which = i;
            final TextView t = text(px(26), 0xD9FFFFFF, regular);
            t.setText(Strings.t(items[i]));
            t.setSingleLine(true);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(px(22), 0, px(22), 0);
            widest = Math.max(widest, t.getPaint().measureText(t.getText().toString()) + 2 * px(22) + 2 * pad);
            final GradientDrawable focus = new GradientDrawable();
            focus.setCornerRadius(px(RADIUS - pad));
            focus.setColor(Color.TRANSPARENT);
            t.setBackground(focus);
            t.setFocusable(true);
            t.setOnFocusChangeListener((v, has) -> {
                tween(t, focus, has, Color.TRANSPARENT, 0x38107C10, px(RADIUS - pad), px(RADIUS - pad));
                t.setTextColor(has ? Color.WHITE : 0xD9FFFFFF);
            });
            t.setOnClickListener(v -> { d.dismiss(); pick.at(which); });
            box.addView(t, new LinearLayout.LayoutParams(-1, rowH));
        }
        d.setContentView(box);

        int[] at = new int[2];
        anchor.getLocationOnScreen(at);
        int tileBottom = at[1] + Math.round(anchor.getHeight() * anchor.getScaleY());
        int w = Math.max(Math.max(Math.round(anchor.getWidth() * anchor.getScaleX()), px(320)), (int) Math.ceil(widest));
        int h = items.length * rowH + 2 * pad;
        int y = tileBottom + px(64);
        if (y + h > getResources().getDisplayMetrics().heightPixels - px(24)) y = at[1] - h - px(16);
        Window win = d.getWindow();
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        win.setGravity(Gravity.TOP | Gravity.START);
        android.view.WindowManager.LayoutParams lp = win.getAttributes();
        lp.x = at[0];
        lp.y = y;
        lp.width = w;
        lp.height = h;
        win.setAttributes(lp);
        d.show();
    }

    private void showEditMenu(final String key) {
        final int heroIdx = heroApps.indexOf(key);
        int rowIdx = -1, colIdx = -1;
        for (int r = 0; r < rowApps.size(); r++) {
            int idx = rowApps.get(r).indexOf(key);
            if (idx >= 0) { rowIdx = r; colIdx = idx; break; }
        }
        if (heroIdx < 0 && rowIdx < 0) return;
        final boolean user = userInstalled(key);
        View anchor = heroIdx >= 0 ? heroTiles.get(heroIdx) : rowTiles.get(getTileIndex(rowIdx, colIdx));
        dropdown(anchor, user ? EDIT_ITEMS : EDIT_ITEMS_SYSTEM, which -> {
            if (which == 0) startMove(key, heroIdx, rowIdx, colIdx);
            else if (which == 1) showAddMenu(rowIdx >= 0 ? getTileIndex(rowIdx, colIdx) : -1);
            else if (which == 3) {
                Uri pkg = Uri.parse("package:" + key);
                try { startActivity(user ? new Intent(Intent.ACTION_DELETE, pkg)
                        : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)); }
                catch (Exception ignored) {}
            } else {
                removeApp(key, heroIdx, rowIdx, colIdx);
            }
        });
    }

    private int getTileIndex(int rowIdx, int colIdx) {
        int idx = 0;
        for (int r = 0; r < rowIdx; r++) idx += rowApps.get(r).size();
        idx += colIdx;
        return idx;
    }

    private void startMove(String key, int heroIdx, int rowIdx, int colIdx) {
        View card = heroIdx >= 0 ? heroTiles.get(heroIdx) : rowTiles.get(getTileIndex(rowIdx, colIdx));
        if (card == null) return;
        movingKey = key;
        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(px(RADIUS));
        outline.setStroke(px(4), LineIcon.XBOX_GREEN);
        ((FrameLayout) card).setForeground(outline);
        moveHint.setVisibility(View.VISIBLE);
        card.requestFocus();
    }

    private boolean moveKey(String key, int code, boolean ok, boolean down) {
        int heroIdx = heroApps.indexOf(key);
        int rowIdx = -1, colIdx = -1;
        for (int r = 0; r < rowApps.size(); r++) {
            int idx = rowApps.get(r).indexOf(key);
            if (idx >= 0) { rowIdx = r; colIdx = idx; break; }
        }

        int step = 0;
        if (code == KeyEvent.KEYCODE_DPAD_LEFT) step = -1;
        else if (code == KeyEvent.KEYCODE_DPAD_RIGHT) step = 1;
        else if (code == KeyEvent.KEYCODE_DPAD_UP) step = -ROW_PER_ROW;
        else if (code == KeyEvent.KEYCODE_DPAD_DOWN) step = ROW_PER_ROW;

        if (step != 0) {
            if (heroIdx >= 0) {
                // Hero can only move to first row
                if (down && step > 0 && !rowApps.isEmpty()) {
                    // Move hero to first position of first row
                    String heroApp = heroApps.remove(0);
                    rowApps.get(0).add(0, heroApp);
                    saveRowLayout();
                    buildAllRows();
                }
            } else if (rowIdx >= 0) {
                List<String> row = rowApps.get(rowIdx);
                int from = colIdx, to = from + step;
                if (down && to >= 0 && to < row.size()) {
                    row.add(to, row.remove(from));
                    updateRowPositions(rowIdx);
                    saveRowLayout();
                }
            }
            return true;
        }
        if (ok || code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_MENU) {
            if (!down) {
                movingKey = null;
                longPressed = false;
                View card = heroIdx >= 0 ? heroTiles.get(heroIdx) : rowTiles.get(getTileIndex(rowIdx, colIdx));
                if (card != null) ((FrameLayout) card).setForeground(null);
                moveHint.setVisibility(View.GONE);
                saveRowLayout();
                refreshApps();
            }
            return true;
        }
        return true;
    }

    private void updateRowPositions(int rowIdx) {
        int y = gridTop + rowIdx * px(ROW_STEP);
        int m = px(MARGIN), g = px(GAP);
        int tileIndex = 0;
        for (int r = 0; r < rowIdx; r++) tileIndex += rowApps.get(r).size();
        List<String> row = rowApps.get(rowIdx);
        for (int i = 0; i < row.size(); i++) {
            int x = m + i * (rowW + g);
            View wrap = (View) rowTiles.get(tileIndex + i).getParent();
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) wrap.getLayoutParams();
            lp.leftMargin = x;
            lp.topMargin = y;
            wrap.setLayoutParams(lp);
        }
    }

    private void removeApp(String key, int heroIdx, int rowIdx, int colIdx) {
        if (heroIdx >= 0) {
            heroApps.remove(heroIdx);
            // Promote first row app to hero
            if (!rowApps.isEmpty() && !rowApps.get(0).isEmpty()) {
                String promoted = rowApps.get(0).remove(0);
                heroApps.add(0, promoted);
            }
        } else if (rowIdx >= 0) {
            rowApps.get(rowIdx).remove(colIdx);
        }
        saveRowLayout();
        focusedKey = ADD;
        buildAllRows();
    }

    private void showInputMenu(final String id) {
        View anchor = tile(id);
        if (anchor == null) return;
        dropdown(anchor, new String[] {Strings.t("Rename"), Strings.t("Remove from home")}, which -> {
            if (which == 0) showInputNames(id);
            else hideInput(id);
        });
    }

    private void showInputNames(final String id) {
        TvInputInfo in = inputById(id);
        if (in == null) return;
        String own = tvInputLabel(in);
        List<String> names = new ArrayList<>();
        names.add(own);
        for (String p : INPUT_PRESETS) if (!p.equals(own)) names.add(p);
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) labels.add(i == 0 ? own : Strings.t(names.get(i)));
        labels.add(Strings.t("Type a name…"));
        panel(Strings.t("Rename"), labels, which -> {
            if (which == names.size()) {
                showInputNameEditor(id, own);
                return;
            }
            setInputName(id, which == 0 ? null : names.get(which));
            focusedKey = id;
            buildAllRows();
        });
    }

    private void showInputNameEditor(final String id, String own) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
        EditText name = new EditText(builder.getContext());
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE);
        name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(24)});
        String custom = inputNames().get(id);
        name.setText(custom != null ? custom : own);
        final String initialName = name.getText().toString();
        name.setSelectAllOnFocus(true);
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(32));
        name.setTextColor(Color.WHITE);
        FrameLayout box = new FrameLayout(builder.getContext());
        box.setPadding(px(40), px(16), px(40), 0);
        box.addView(name, new FrameLayout.LayoutParams(-1, -2));
        final AlertDialog dialog = builder.setTitle(Strings.t("Rename"))
                .setView(box)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        Runnable save = () -> {
            setInputName(id, name.getText().toString());
            dialog.dismiss();
            focusedKey = id;
            buildAllRows();
        };
        name.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) { save.run(); return true; }
            return false;
        });
        Window window = dialog.getWindow();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(RADIUS));
        bg.setColor(0xFF1A1A1A);
        bg.setStroke(Math.max(1, px(2)), 0x33107C10);
        window.setBackgroundDrawable(bg);
        dialog.show();
        window.setLayout(px(800), ViewGroup.LayoutParams.WRAP_CONTENT);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save.run());
        name.requestFocus();
        name.selectAll();
        name.post(() -> {
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .showSoftInput(name, InputMethodManager.SHOW_IMPLICIT);
            name.postDelayed(() -> {
                if (dialog.isShowing() && name.hasFocus()
                        && initialName.equals(name.getText().toString())) name.selectAll();
            }, 500);
        });
    }

    private void hideInput(String id) {
        Set<String> hidden = hiddenInputs();
        hidden.add(id);
        saveHiddenInputs(hidden);
        focusedKey = ADD;
        buildAllRows();
    }

    private void showHiddenInputs() {
        final List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Set<String> hidden = hiddenInputs();
        for (TvInputInfo in : allInputs()) {
            if (!hidden.contains(in.getId())) continue;
            ids.add(in.getId());
            labels.add(inputLabel(in));
        }
        if (ids.isEmpty()) return;
        panel(Strings.t("Show hidden inputs"), labels, which -> {
            Set<String> now = hiddenInputs();
            now.remove(ids.get(which));
            saveHiddenInputs(now);
            focusedKey = ids.get(which);
            buildAllRows();
        });
    }

    private void showAddMenu(final int replaceIndex) {
        final PackageManager pm = getPackageManager();
        TreeMap<String, String> byLabel = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String category : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                String p = ri.activityInfo.packageName;
                boolean inHero = heroApps.contains(p);
                boolean inRows = false;
                for (List<String> row : rowApps) if (row.contains(p)) { inRows = true; break; }
                if (inHero || inRows || byLabel.containsValue(p) || p.equals(getPackageName())) continue;
                String label = labelOf(p);
                if (!byLabel.containsKey(label)) byLabel.put(label, p);
            }
        }
        if (byLabel.isEmpty()) {
            panel(Strings.t("Every app is already here"), Collections.singletonList("OK"), which -> {});
            return;
        }
        final List<String> pkgs = new ArrayList<>(byLabel.values());
        String title = replaceIndex < 0 ? Strings.t("Add an app")
                : String.format(Strings.t("Replace %s"), labelOf(getAppAtIndex(replaceIndex)));
        panel(title, new ArrayList<>(byLabel.keySet()), pos -> fit(pm.getApplicationIcon(pkgs.get(pos)), px(48), px(48)),
                px(48), -1, null, which -> {
            String newPkg = pkgs.get(which);
            if (replaceIndex < 0) {
                // Add to first row that has space, or create new row
                for (List<String> row : rowApps) {
                    if (row.size() < ROW_PER_ROW) {
                        row.add(newPkg);
                        break;
                    }
                }
            } else {
                setAppAtIndex(replaceIndex, newPkg);
            }
            saveRowLayout();
            focusedKey = newPkg;
            buildAllRows();
        });
    }

    private String getAppAtIndex(int flatIndex) {
        if (flatIndex == 0 && !heroApps.isEmpty()) return heroApps.get(0);
        int idx = flatIndex - (heroApps.isEmpty() ? 0 : 1);
        for (List<String> row : rowApps) {
            if (idx < row.size()) return row.get(idx);
            idx -= row.size();
        }
        return "";
    }

    private void setAppAtIndex(int flatIndex, String newPkg) {
        if (flatIndex == 0 && !heroApps.isEmpty()) {
            heroApps.set(0, newPkg);
            return;
        }
        int idx = flatIndex - (heroApps.isEmpty() ? 0 : 1);
        for (List<String> row : rowApps) {
            if (idx < row.size()) {
                row.set(idx, newPkg);
                return;
            }
            idx -= row.size();
        }
    }

    private String labelOf(String pkg) {
        PackageManager pm = getPackageManager();
        try { return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); }
        catch (Exception e) { return pkg; }
    }

    private void saveRowLayout() {
        // Save hero + all rows as single comma-separated list
        List<String> all = new ArrayList<>();
        all.addAll(heroApps);
        for (List<String> row : rowApps) all.addAll(row);
        getSharedPreferences(PREFS, 0).edit().putString(PREF_APPS, android.text.TextUtils.join(",", all)).apply();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, 0);
    }

    private Map<String, String> inputNames() {
        Map<String, String> out = new HashMap<>();
        for (String line : prefs().getString(PREF_INPUT_NAMES, "").split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) out.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return out;
    }

    private void setInputName(String id, String name) {
        if (name != null) {
            name = name.replace("\r", "").replace("\n", "").trim();
            if (name.isEmpty()) name = null;
        }
        Map<String, String> names = inputNames();
        if (name == null) names.remove(id);
        else names.put(id, name);
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : names.entrySet()) {
            if (out.length() > 0) out.append('\n');
            out.append(e.getKey()).append('=').append(e.getValue());
        }
        prefs().edit().putString(PREF_INPUT_NAMES, out.toString()).apply();
    }

    private Set<String> hiddenInputs() {
        Set<String> out = new HashSet<>();
        for (String id : prefs().getString(PREF_HIDDEN_INPUTS, "").split("\n")) if (!id.isEmpty()) out.add(id);
        return out;
    }

    private void saveHiddenInputs(Set<String> ids) {
        prefs().edit().putString(PREF_HIDDEN_INPUTS, android.text.TextUtils.join("\n", new TreeSet<>(ids))).apply();
    }

    private static boolean isInput(String key) {
        return key.indexOf('/') > 0;
    }

    private List<TvInputInfo> hdmiInputs() {
        List<TvInputInfo> out = new ArrayList<>();
        Set<String> hidden = hiddenInputs();
        for (TvInputInfo in : allInputs()) if (!hidden.contains(in.getId())) out.add(in);
        return out.size() > 4 ? out.subList(0, 4) : out;
    }

    private boolean countsAsInput(TvInputInfo in) {
        return in.getType() == TvInputInfo.TYPE_HDMI && in.getParentId() == null && !in.isHidden(this);
    }

    private List<TvInputInfo> allInputs() {
        List<TvInputInfo> out = new ArrayList<>();
        TvInputManager tim = (TvInputManager) getSystemService(Context.TV_INPUT_SERVICE);
        if (tim == null) return out;
        for (TvInputInfo in : tim.getTvInputList()) if (countsAsInput(in)) out.add(in);
        Collections.sort(out, (a, b) -> a.getId().compareTo(b.getId()));
        return out;
    }

    static boolean isBox(Context c) {
        TvInputManager tim = (TvInputManager) c.getSystemService(Context.TV_INPUT_SERVICE);
        if (tim != null) for (TvInputInfo in : tim.getTvInputList()) if (in.isPassthroughInput()) return false;
        return true; // Default to TV
    }

    private TvInputInfo inputById(String id) {
        for (TvInputInfo in : allInputs()) if (in.getId().equals(id)) return in;
        return null;
    }

    private String inputLabel(TvInputInfo in) {
        String custom = inputNames().get(in.getId());
        return custom != null ? Strings.t(custom) : tvInputLabel(in);
    }

    private String tvInputLabel(TvInputInfo in) {
        String custom = inputLabelOrNull(in.loadCustomLabel(this));
        if (custom != null) return custom;
        String label = inputLabelOrNull(in.loadLabel(this));
        return label != null ? label : "HDMI";
    }

    private static String inputLabelOrNull(CharSequence raw) {
        if (raw == null || raw.length() == 0) return null;
        String label = withoutDeviceType(raw.toString());
        return "Philips".equalsIgnoreCase(android.os.Build.MANUFACTURER)
                && (label.isEmpty() || "null".equals(label)) ? null : label;
    }

    private static String withoutDeviceType(String label) {
        if (!"Philips".equalsIgnoreCase(android.os.Build.MANUFACTURER)) return label;
        int amp = label.lastIndexOf('&');
        if (amp >= 0 && (label.endsWith("&") || label.endsWith("&null"))) return label.substring(0, amp).trim();
        return amp > 0 && label.substring(amp + 1).matches("[A-Z][A-Z0-9_]{2,}") ? label.substring(0, amp).trim() : label;
    }

    private boolean userInstalled(String pkg) {
        try { return (getPackageManager().getApplicationInfo(pkg, 0).flags & ApplicationInfo.FLAG_SYSTEM) == 0; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private static Intent launchIntent(PackageManager pm, String pkg) {
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        return i != null ? i : pm.getLaunchIntentForPackage(pkg);
    }

    private void showWallpapers() {
        final int size = px(40);
        panel(Strings.t("Wallpaper"), Arrays.asList(WALLPAPER_NAMES), pos -> {
            int[] c = WALLPAPERS[pos];
            GradientDrawable dot = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {glow(c[3], c[0]), c[1], glow(c[4], c[0])});
            dot.setShape(GradientDrawable.OVAL);
            dot.setStroke(Math.max(1, px(2)), 0x26FFFFFF);
            dot.setSize(size, size);
            return dot;
        }, size, wallpaper(), this::showWallpaper, which -> {
            getSharedPreferences(PREFS, 0).edit().putString(PREF_WALLPAPER, WALLPAPER_NAMES[which]).apply();
            showWallpaper(which);
        });
    }

    private int wallpaper() {
        String saved = getSharedPreferences(PREFS, 0).getString(PREF_WALLPAPER, null);
        return Math.max(0, Arrays.asList(WALLPAPER_NAMES).indexOf(saved));
    }

    private void showWallpaper(int i) {
        getWindow().setBackgroundDrawable(background(WALLPAPERS[i]));
    }

    private Drawable background(int[] c) {
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {c[0], c[1], c[2]});
        GradientDrawable top = radial(c[3], 0.08f, -0.12f, px(1250));
        GradientDrawable bottom = radial(c[4], 1.0f, 1.1f, px(1000));
        for (GradientDrawable g : new GradientDrawable[] {base, top, bottom}) g.setDither(true);
        Drawable layers = new LayerDrawable(new Drawable[] {base, top, bottom});
        int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
        try {
            Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            layers.setBounds(0, 0, w, h);
            layers.draw(new Canvas(bm));
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                Bitmap hw = bm.copy(Bitmap.Config.HARDWARE, false);
                if (hw != null) { bm.recycle(); bm = hw; }
            }
            return new BitmapDrawable(getResources(), bm);
        } catch (Throwable t) { return layers; }
    }

    private static int glow(int glow, int base) {
        float a = Math.min(1f, 3 * (glow >>> 24) / 255f);
        int r = Math.round(Color.red(base) + (Color.red(glow) - Color.red(base)) * a);
        int g = Math.round(Color.green(base) + (Color.green(glow) - Color.green(base)) * a);
        int b = Math.round(Color.blue(base) + (Color.blue(glow) - Color.blue(base)) * a);
        return Color.rgb(r, g, b);
    }

    private static GradientDrawable radial(int color, float cx, float cy, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[] {color, color & 0x00FFFFFF});
        g.setGradientCenter(cx, cy);
        g.setGradientRadius(r);
        return g;
    }

    private View tile(String key) {
        for (View t : heroTiles) if (t.getTag().equals(key)) return t;
        for (View t : rowTiles) if (t.getTag().equals(key)) return t;
        return null;
    }

    private static void loadFonts() {
        if (regular != null) return;
        regular = fromFile("/system/fonts/MILanPro_Normal.ttf", Typeface.create("sans-serif", Typeface.NORMAL));
        semibold = fromFile("/system/fonts/MILanPro_SemiBold.ttf", Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    private static Typeface fromFile(String path, Typeface fallback) {
        try { return new File(path).exists() ? Typeface.createFromFile(path) : fallback; }
        catch (Exception e) { return fallback; }
    }

    private Drawable fit(Drawable d, int w, int h) {
        try {
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            int iw = d.getIntrinsicWidth(), ih = d.getIntrinsicHeight();
            if (iw <= 0 || ih <= 0) { iw = w; ih = h; }
            float s = Math.max((float) w / iw, (float) h / ih);
            int dw = Math.round(iw * s), dh = Math.round(ih * s);
            d.setBounds((w - dw) / 2, (h - dh) / 2, (w - dw) / 2 + dw, (h - dh) / 2 + dh);
            d.draw(new Canvas(b));
            return new BitmapDrawable(getResources(), b);
        } catch (Throwable t) { return d; }
    }

    private int px(int v) {
        return Math.round(v * scale);
    }

    private TextClock clock(String f12, String f24, int px, int color, Typeface tf) {
        TextClock c = new TextClock(this);
        c.setFormat12Hour(f12);
        c.setFormat24Hour(f24);
        c.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        c.setTextColor(color);
        c.setTypeface(tf);
        return c;
    }

    private TextView text(int px, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        t.setTextColor(color);
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    private static FrameLayout.LayoutParams at(int x, int y, int w, int h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h);
        lp.leftMargin = x;
        lp.topMargin = y;
        return lp;
    }
}