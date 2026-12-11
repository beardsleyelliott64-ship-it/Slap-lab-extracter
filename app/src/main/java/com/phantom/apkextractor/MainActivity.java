package com.phantom.apkextractor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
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
    private TextView status;
    private LinearLayout list;

    static class AppItem {
        String label, packageName, version;
        ApplicationInfo info;
        AppItem(String l, String p, String v, ApplicationInfo i) {
            label=l; packageName=p; version=v; info=i;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        scanApps();
    }

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextColor(0xffe8f1ff); t.setTextSize(size);
        return t;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(18));
        root.setBackgroundColor(0xff080d19);
        scroll.addView(root);

        TextView title = text("PHANTOM APK EXTRACTOR", 22);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0,0,0,dp(10));
        root.addView(title);

        TextView intro = text("Find installed apps and export their accessible APK package files.", 14);
        intro.setTextColor(0xff91a8c5);
        intro.setGravity(Gravity.CENTER);
        root.addView(intro);

        Button refresh = new Button(this);
        refresh.setText("SCAN INSTALLED APPS");
        root.addView(refresh);
        refresh.setOnClickListener(v -> scanApps());

        status = text("Scanning…", 13);
        status.setPadding(0,dp(12),0,dp(12));
        root.addView(status);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        TextView note = text("Only exports APK files that Android makes readable to this app. Some games use split packages; those are included in one .zip export. This tool does not extract private app data, credentials or authentication tokens.", 12);
        note.setTextColor(0xff91a8c5);
        note.setPadding(0,dp(18),0,0);
        root.addView(note);

        setContentView(scroll);
    }

    private void scanApps() {
        list.removeAllViews();
        apps.clear();
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> installed = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo ai : installed) {
            if (ai.packageName.equals(getPackageName())) continue;
            try {
                PackageInfo pi = pm.getPackageInfo(ai.packageName, 0);
                String label = pm.getApplicationLabel(ai).toString();
                String version = pi.versionName == null ? "unknown" : pi.versionName;
                apps.add(new AppItem(label, ai.packageName, version, ai));
            } catch (Exception ignored) {}
        }
        apps.sort((a,b) -> a.label.compareToIgnoreCase(b.label));
        status.setText(apps.size() + " installed applications found. Select an app to export its APK files.");
        for (AppItem item : apps) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12),dp(10),dp(12),dp(10));
            card.setBackgroundColor(0xff14233a);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,-2);
            cp.setMargins(0,dp(5),0,dp(5));
            list.addView(card,cp);

            TextView name = text(item.label,17);
            card.addView(name);
            TextView detail = text(item.packageName + "\nVersion: " + item.version,11);
            detail.setTextColor(0xff91a8c5);
            card.addView(detail);

            Button export = new Button(this);
            export.setText("EXPORT APK");
            card.addView(export);
            export.setOnClickListener(v -> {
                selected = item;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/zip");
                intent.putExtra(Intent.EXTRA_TITLE, safeName(item.label) + "-APK-files.zip");
                startActivityForResult(intent, CREATE_EXPORT);
            });
        }
    }

    private String safeName(String s) { return s.replaceAll("[^A-Za-z0-9._-]", "_"); }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (requestCode == CREATE_EXPORT && resultCode == RESULT_OK && data != null && data.getData() != null && selected != null) {
            Uri uri = data.getData();
            AppItem item = selected;
            status.setText("Exporting " + item.label + "…");
            new Thread(() -> exportPackage(item, uri)).start();
        }
    }

    private void exportPackage(AppItem item, Uri destination) {
        ArrayList<String> paths = new ArrayList<>();
        if (item.info.sourceDir != null) paths.add(item.info.sourceDir);
        if (item.info.splitSourceDirs != null) paths.addAll(Arrays.asList(item.info.splitSourceDirs));
        int copied = 0;
        String error = null;
        try (OutputStream raw = getContentResolver().openOutputStream(destination);
             ZipOutputStream zip = new ZipOutputStream(raw)) {
            if (raw == null) throw new IOException("Could not open destination file.");
            for (int i=0; i<paths.size(); i++) {
                File f = new File(paths.get(i));
                if (!f.isFile() || !f.canRead()) continue;
                zip.putNextEntry(new ZipEntry(i == 0 ? "base.apk" : "split_" + i + ".apk"));
                try (InputStream in = new FileInputStream(f)) {
                    byte[] buffer = new byte[64*1024];
                    int n;
                    while ((n=in.read(buffer)) > 0) zip.write(buffer,0,n);
                }
                zip.closeEntry();
                copied++;
            }
            if (copied == 0) error = "Android did not expose readable APK files for this app.";
        } catch (Exception e) { error = e.getMessage(); }
        final int count = copied;
        final String problem = error;
        runOnUiThread(() -> {
            if (problem == null) status.setText("Export complete: " + count + " APK file(s) saved in the selected location.");
            else status.setText("Export finished with a limitation: " + problem);
        });
    }
}
