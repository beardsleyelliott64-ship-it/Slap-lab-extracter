package com.phantom.injector;
import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
    static final int BG = 0xff07122b, PANEL = 0xff102046, ORANGE = 0xffff8a3d, WHITE = 0xfff4f7fc,
            MUTED = 0xff9eb0c8, GREEN = 0xff6ce0a0, RED = 0xffff817c;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, String> results = new HashMap<>(); // this session only
    private LinearLayout page;
    private ProgressBar bar;
    private String tab = "Dashboard", status = "Ready";
    private int percent = 0;
    private boolean busy;
    private Qmod pending;

    @Override public void onCreate(Bundle b) { super.onCreate(b); render(); }

    private File root() { File f = new File(getFilesDir(), "plugins"); f.mkdirs(); return f; }
    private List<File> plugins() {
        List<File> out = new ArrayList<>();
        for (File d : root().listFiles()) if (new File(d, "mod.json").isFile()) out.add(d);
        return out;
    }
    private JSONObject meta(File dir) {
        try { return new JSONObject(new String(Files.readAllBytes(new File(dir, "mod.json").toPath()), "UTF-8")); }
        catch (Exception e) { return new JSONObject(); }
    }
    private void log(String s) {
        try (FileWriter w = new FileWriter(new File(getFilesDir(), "log.txt"), true)) {
            w.write(new Date() + "  " + s + "\n");
        } catch (IOException ignored) { }
    }
    private void step(int p, String s) { percent = p; status = s; log(s); render(); }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(20), dp(20), dp(20));
        scroll.addView(page);
        setContentView(scroll);
        text(page, "PHANTOM INJECTOR", 24, WHITE);
        LinearLayout nav = new LinearLayout(this);
        for (String t : new String[]{"Dashboard", "Plugins", "Logs"})
            button(nav, t, t.equals(tab), () -> { tab = t; render(); });
        page.addView(nav);
        LinearLayout p = card();
        text(p, status, 14, WHITE);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgress(percent);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ORANGE));
        p.addView(bar);
        text(p, percent + "%", 12, MUTED);
        if (tab.equals("Dashboard")) dashboard();
        else if (tab.equals("Plugins")) pluginList();
        else logs();
    }

    private void dashboard() {
        LinearLayout g = card();
        text(g, "GORILLA TAG", 12, ORANGE);
        try {
            String v = getPackageManager().getPackageInfo(Qmod.GAME, 0).versionName;
            text(g, "Installed, version " + v + ". No version is verified as supported.", 15, WHITE);
        } catch (Exception e) { text(g, "Not installed", 15, RED); }
        LinearLayout l = card();
        text(l, "IN-GAME LOADER", 12, ORANGE);
        text(l, "LOADER NOT DETECTED", 18, RED);
        text(l, "Phantom has no supported way to load plugins into Gorilla Tag. \"Test load\" runs a plugin in Phantom's own host process, not in the game.", 13, MUTED);
        int on = 0;
        for (File d : plugins()) if (!new File(d, "disabled").exists()) on++;
        LinearLayout c = card();
        text(c, plugins().size() + " in library  •  " + on + " enabled  •  Phantom loader 2.0.0", 15, WHITE);
    }

    private void pluginList() {
        button(page, "Select QMOD", true, () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, 1);
        });
        if (pending != null) {
            LinearLayout c = card();
            describe(c, pending.meta);
            text(c, "Validated: ARM64, package ID, files present", 13, GREEN);
            button(c, "Add to library", true, () -> {
                try {
                    pending.install(root());
                    results.remove(pending.meta.optString("id"));
                    pending = null;
                    step(100, "PLUGIN INSTALLED in Phantom library (not in the game)");
                } catch (Exception e) { step(0, "PLUGIN ERROR: " + e.getMessage()); }
            });
        }
        for (File d : plugins()) {
            JSONObject m = meta(d);
            boolean off = new File(d, "disabled").exists();
            LinearLayout c = card();
            describe(c, m);
            text(c, off ? "Disabled" : "Enabled", 13, off ? MUTED : GREEN);
            String r = results.get(d.getName());
            if (r != null) text(c, r, 13, r.startsWith("LOADED") ? GREEN : RED);
            if (!off) button(c, "Test load", true, () -> testLoad(d, m));
            button(c, off ? "Enable" : "Disable", false, () -> {
                File f = new File(d, "disabled");
                if (off) f.delete(); else try { f.createNewFile(); } catch (IOException e) { log(e.getMessage()); }
                log((off ? "Enabled " : "Disabled ") + d.getName());
                render();
            });
            button(c, "Inspect", false, () -> new AlertDialog.Builder(this).setTitle("mod.json").setMessage(m.toString()).show());
            button(c, "Remove", false, () -> { Qmod.remove(d); step(0, "Removed " + d.getName()); });
        }
    }

    private void describe(LinearLayout c, JSONObject m) {
        text(c, m.optString("name"), 18, WHITE);
        text(c, m.optString("author", "Unknown author") + "  •  v" + m.optString("version") + "  •  arm64-v8a", 13, MUTED);
        text(c, m.optString("packageId") + "\nIn-game loader: unavailable", 12, MUTED);
    }

    private void testLoad(File dir, JSONObject m) {
        if (busy) return;
        busy = true;
        List<String> libs = new ArrayList<>();
        for (String key : new String[]{"libraryFiles", "modFiles"}) {
            JSONArray a = m.optJSONArray(key);
            for (int i = 0; a != null && i < a.length(); i++) libs.add(new File(dir, a.optString(i)).getPath());
        }
        boolean[] done = {false};
        ResultReceiver out = new ResultReceiver(ui) {
            @Override protected void onReceiveResult(int code, Bundle b) {
                if (!done[0]) { done[0] = true; finishLoad(dir, b.getString("result")); }
            }
        };
        step(50, "Loading " + m.optString("name") + " in test host");
        try {
            startService(new Intent(this, HostService.class).putExtra("out", out).putExtra("libs", libs.toArray(new String[0])));
        } catch (Exception e) { done[0] = true; finishLoad(dir, "ERROR " + e.getMessage()); return; }
        ui.postDelayed(() -> {
            if (!done[0]) { done[0] = true; finishLoad(dir, "ERROR no reply: the plugin crashed or hung"); }
        }, 8000);
    }
    private void finishLoad(File dir, String r) {
        busy = false;
        boolean ok = r.startsWith("OK");
        results.put(dir.getName(), (ok ? "LOADED in test host: " : "PLUGIN ERROR: ") + r);
        step(ok ? 100 : 0, dir.getName() + ": " + results.get(dir.getName()));
    }

    private void logs() {
        String s = "No activity yet";
        try { s = new String(Files.readAllBytes(new File(getFilesDir(), "log.txt").toPath()), "UTF-8"); }
        catch (IOException ignored) { }
        text(card(), s, 12, MUTED);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 1 || res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        pending = null;
        tab = "Plugins";
        step(30, "Reading and validating QMOD");
        new Thread(() -> {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Qmod q = Qmod.read(in);
                ui.post(() -> { pending = q; step(70, "Validation passed"); });
            } catch (Exception e) { ui.post(() -> step(0, "Rejected: " + e.getMessage())); }
        }).start();
    }

    private int dp(int n) { return (int) (n * getResources().getDisplayMetrics().density); }
    private GradientDrawable round(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        return d;
    }
    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(round(PANEL));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        page.addView(c, lp);
        return c;
    }
    private void text(LinearLayout parent, String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        parent.addView(t);
    }
    private void button(LinearLayout parent, String s, boolean primary, Runnable action) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(primary ? BG : ORANGE);
        b.setBackground(round(primary ? ORANGE : 0xff1a3060));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(0, dp(8), dp(8), 0);
        b.setOnClickListener((View v) -> { if (!busy) action.run(); });
        parent.addView(b, lp);
    }
}
