package com.phantom.apkextractor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int CREATE_EXPORT = 41;
    private final ArrayList<AppItem> apps = new ArrayList<>();
    private AppItem selected;
    private TextView status, count;
    private LinearLayout list;
    private EditText search;
    private ProgressBar progress;
    private int cobalt = 0xff3978ff;

    static class AppItem {
        String label, packageName, version;
        ApplicationInfo info;
        long size;
        boolean split;
        AppItem(String l, String p, String v, ApplicationInfo i) {
            label=l; packageName=p; version=v; info=i;
            split = i.splitSourceDirs != null && i.splitSourceDirs.length > 0;
            size = fileSize(i.sourceDir);
            if (i.splitSourceDirs != null) for (String path : i.splitSourceDirs) size += fileSize(path);
        }
        static long fileSize(String path) {
            if (path == null) return 0;
            File f = new File(path);
            return f.isFile() ? f.length() : 0;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        scanApps();
    }

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextColor(color); t.setTextSize(size);
        return t;
    }

    private GradientDrawable bg(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = text(value,size,color);
        if (bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }

    private void buildUi() {
        getWindow().setStatusBarColor(0xff080d19);
        getWindow().setNavigationBarColor(0xff080d19);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(24),dp(18),dp(24));
        root.setBackgroundColor(0xff080d19);
        scroll.addView(root);

        TextView brand = label("PHANTOM",13,cobalt,true);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand);
        TextView title = label("APK EXTRACTOR",25,0xfff2f6ff,true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0,dp(4),0,dp(5));
        root.addView(title);
        TextView intro = text("Find a game installed on your Quest and save its APK files.",13,0xff9aacc8);
        intro.setGravity(Gravity.CENTER);
        root.addView(intro);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(0xfff2f6ff);
        search.setHintTextColor(0xff7185a5);
        search.setHint("Search installed games…");
        search.setTextSize(15);
        search.setPadding(dp(15),0,dp(15),0);
        search.setBackground(bg(0xff111d31,14,0xff263d60));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,dp(52));
        sp.setMargins(0,dp(22),0,dp(12));
        root.addView(search,sp);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        count = label("Scanning Quest…",12,0xffa8bad4,true);
        row.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        Button refresh = button("REFRESH");
        row.addView(refresh);
        root.addView(row);
        refresh.setOnClickListener(v -> scanApps());

        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1,dp(4));
        pp.setMargins(0,dp(12),0,dp(8));
        root.addView(progress,pp);

        status = text("Choose a game to export.",12,0xff8fa5c5);
        status.setPadding(0,dp(5),0,dp(10));
        root.addView(status);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        TextView note = text("Single-package games are saved as .apk. Games with split APKs are saved as .apks so all package parts stay together. Export only files Android makes readable; this does not access private game data or bypass authentication.",11,0xff7185a5);
        note.setPadding(dp(2),dp(20),dp(2),0);
        root.addView(note);
        setContentView(scroll);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { renderApps(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(11);
        b.setTextColor(0xffffffff);
        b.setAllCaps(false);
        b.setBackground(bg(cobalt,12,0));
        return b;
    }

    private void scanApps() {
        if (list == null) return;
        list.removeAllViews();
        apps.clear();
        count.setText("Scanning Quest…");
        status.setText("Reading installed application list…");
        progress.setVisibility(View.VISIBLE);
        new Thread(() -> {
            ArrayList<AppItem> found = new ArrayList<>();
            PackageManager pm = getPackageManager();
            List<ApplicationInfo> installed = pm.getInstalledApplications(PackageManager.GET_META_DATA);
            for (ApplicationInfo ai : installed) {
                if (ai.packageName.equals(getPackageName())) continue;
                try {
                    PackageInfo pi = pm.getPackageInfo(ai.packageName, 0);
                    String name = pm.getApplicationLabel(ai).toString();
                    String version = pi.versionName == null ? "unknown" : pi.versionName;
                    found.add(new AppItem(name,ai.packageName,version,ai));
                } catch (Exception ignored) {}
            }
            found.sort((a,b) -> a.label.compareToIgnoreCase(b.label));
            runOnUiThread(() -> {
                apps.addAll(found);
                progress.setVisibility(View.GONE);
                count.setText(apps.size()+" installed apps");
                status.setText("Search by game name, then tap Save APK.");
                renderApps(search.getText().toString());
            });
        }).start();
    }

    private void renderApps(String query) {
        if (list == null) return;
        list.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        PackageManager pm = getPackageManager();
        for (AppItem item : apps) {
            if (!item.label.toLowerCase(Locale.ROOT).contains(q) &&
                !item.packageName.toLowerCase(Locale.ROOT).contains(q)) continue;
            shown++;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12),dp(12),dp(10),dp(12));
            card.setBackground(bg(0xff111e32,15,0xff203858));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,-2);
            cp.setMargins(0,dp(5),0,dp(5));
            list.addView(card,cp);

            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(pm.getApplicationIcon(item.info)); } catch(Exception ignored) {}
            card.addView(icon,new LinearLayout.LayoutParams(dp(46),dp(46)));

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            details.setPadding(dp(11),0,dp(7),0);
            card.addView(details,new LinearLayout.LayoutParams(0,-2,1));
            details.addView(label(item.label,15,0xfff0f5ff,true));
            String pkg = item.packageName;
            if (pkg.length() > 28) pkg = pkg.substring(0,26)+"…";
            details.addView(text(pkg,10,0xff8299b9));
            String info = "v"+item.version+"  •  "+formatSize(item.size)+(item.split ? "  •  SPLIT" : "");
            details.addView(text(info,10,item.split ? 0xffffbd69 : 0xff91a8c8));

            Button save = button("SAVE APK");
            card.addView(save,new LinearLayout.LayoutParams(dp(88),dp(42)));
            save.setOnClickListener(v -> chooseDestination(item));
        }
        if (shown == 0) {
            TextView empty = text(q.isEmpty() ? "No installed apps found." : "No matches. Try another game name.",13,0xff91a8c8);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0,dp(30),0,dp(30));
            list.addView(empty);
        }
        count.setText(q.isEmpty() ? apps.size()+" installed apps" : shown+" matching apps");
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "size unavailable";
        if (bytes < 1024L*1024L) return (bytes/1024)+" KB";
        return String.format(Locale.UK,"%.1f MB",bytes/(1024.0*1024.0));
    }

    private String safeName(String s) { return s.replaceAll("[^A-Za-z0-9._-]","_"); }

    private void chooseDestination(AppItem item) {
        selected = item;
        boolean split = item.info.splitSourceDirs != null && item.info.splitSourceDirs.length > 0;
        String ext = split ? ".apks" : ".apk";
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(split ? "application/zip" : "application/vnd.android.package-archive");
        intent.putExtra(Intent.EXTRA_TITLE,safeName(item.label)+ext);
        startActivityForResult(intent,CREATE_EXPORT);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (requestCode == CREATE_EXPORT && resultCode == RESULT_OK && data != null && data.getData() != null && selected != null) {
            Uri uri = data.getData();
            AppItem item = selected;
            status.setText("Saving "+item.label+"…");
            progress.setVisibility(View.VISIBLE);
            new Thread(() -> exportPackage(item,uri)).start();
        }
    }

    private void exportPackage(AppItem item,Uri destination) {
        ArrayList<String> paths = new ArrayList<>();
        if (item.info.sourceDir != null) paths.add(item.info.sourceDir);
        if (item.info.splitSourceDirs != null) paths.addAll(Arrays.asList(item.info.splitSourceDirs));
        int copied = 0;
        String error = null;
        boolean split = paths.size() > 1;
        try {
            OutputStream raw = getContentResolver().openOutputStream(destination);
            if (raw == null) throw new IOException("Could not open the selected destination.");
            if (split) {
                try (ZipOutputStream zip = new ZipOutputStream(raw)) {
                    for (int i=0;i<paths.size();i++) {
                        File f = new File(paths.get(i));
                        if (!f.isFile() || !f.canRead()) continue;
                        zip.putNextEntry(new ZipEntry(i == 0 ? "base.apk" : "split_"+i+".apk"));
                        try (InputStream in = new FileInputStream(f)) {
                            byte[] buffer = new byte[64*1024]; int n;
                            while ((n=in.read(buffer)) > 0) zip.write(buffer,0,n);
                        }
                        zip.closeEntry(); copied++;
                    }
                }
            } else {
                try (OutputStream out = raw) {
                    File f = new File(paths.get(0));
                    if (!f.isFile() || !f.canRead()) throw new IOException("Android did not expose a readable APK file.");
                    try (InputStream in = new FileInputStream(f)) {
                        byte[] buffer = new byte[64*1024]; int n;
                        while ((n=in.read(buffer)) > 0) out.write(buffer,0,n);
                    }
                    copied = 1;
                }
            }
            if (copied == 0) error = "Android did not expose readable APK files for this app.";
        } catch (Exception e) { error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
        final int total = copied;
        final String problem = error;
        runOnUiThread(() -> {
            progress.setVisibility(View.GONE);
            if (problem == null) status.setText("Saved "+item.label+" successfully ("+total+" APK file"+(total==1?"":"s")+").");
            else status.setText("Could not fully export "+item.label+": "+problem);
        });
    }
}
