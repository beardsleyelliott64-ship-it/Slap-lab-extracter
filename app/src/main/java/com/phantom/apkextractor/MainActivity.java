package com.phantom.apkextractor;

import android.app.Activity;
import android.content.Context;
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
import java.util.zip.ZipFile;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;

public class MainActivity extends Activity {
    private static final int CREATE_EXPORT = 41;
    private static final int OPEN_METADATA_APK = 43;
    private static final int SAVE_METADATA_FILE = 44;
    private static final int OPEN_INJECT_APK = 45;
    private static final int OPEN_INJECT_ZIP = 46;
    private static final int SAVE_INJECTED_APK = 47;
    private final ArrayList<AppItem> apps = new ArrayList<>();
    private AppItem selected;
    private TextView status, count;
    private LinearLayout list;
    private EditText search;
    private ProgressBar progress;
    private int cobalt = 0xff3978ff;
    private boolean userAppsOnly = true;
    private boolean largestFirst = false;
    private Uri metadataSource;
    private File extractedMetadata;
    private Uri injectApkUri, injectZipUri;
    private TextView injectorStatus;
    private String injectorPreview = "";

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

        LinearLayout metadataPanel = new LinearLayout(this);
        metadataPanel.setOrientation(LinearLayout.VERTICAL);
        metadataPanel.setPadding(dp(14),dp(13),dp(14),dp(13));
        metadataPanel.setBackground(bg(0xff101f38,16,0xff31558a));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1,-2);
        mp.setMargins(0,dp(18),0,0);
        root.addView(metadataPanel,mp);
        metadataPanel.addView(label("IL2CPP METADATA EXTRACTOR",11,0xff78a9ff,true));
        TextView metadataHint = text("Select a game APK and extract global-metadata.dat when it is packaged inside the APK.",12,0xffb5c7e2);
        metadataHint.setPadding(0,dp(5),0,dp(10));
        metadataPanel.addView(metadataHint);
        Button metadataButton = button("EXTRACT GLOBAL-METADATA.DAT");
        metadataPanel.addView(metadataButton,new LinearLayout.LayoutParams(-1,dp(46)));
        metadataButton.setOnClickListener(v -> chooseMetadataApk());

        LinearLayout injectorPanel = new LinearLayout(this);
        injectorPanel.setOrientation(LinearLayout.VERTICAL);
        injectorPanel.setPadding(dp(14),dp(13),dp(14),dp(13));
        injectorPanel.setBackground(bg(0xff101f38,16,0xff31558a));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1,-2);
        ip.setMargins(0,dp(12),0,0);
        root.addView(injectorPanel,ip);
        injectorPanel.addView(label("APK ZIP INJECTOR",11,0xff78a9ff,true));
        TextView injectorHint = text("Select an APK and a ZIP. Phantom validates the archive, previews every accepted/skipped file, adds data-only files under assets/phantom-injected/, rebuilds, signs and verifies the result. This does NOT install or execute plugins, DLLs, C# code or native mods.",12,0xffb5c7e2);
        injectorHint.setPadding(0,dp(5),0,dp(10));
        injectorPanel.addView(injectorHint);
        Button pickApk = button("1 · SELECT APK");
        injectorPanel.addView(pickApk,new LinearLayout.LayoutParams(-1,dp(44)));
        LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(-1,dp(44)); zlp.setMargins(0,dp(7),0,0);
        Button pickZip = button("2 · SELECT ZIP"); injectorPanel.addView(pickZip,zlp);
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(-1,dp(46)); xlp.setMargins(0,dp(7),0,0);
        Button inject = button("PREVIEW & INJECT · SIGN APK"); injectorPanel.addView(inject,xlp);
        injectorStatus = text("No APK or ZIP selected.",11,0xff91a8c8);
        injectorStatus.setPadding(0,dp(8),0,0); injectorPanel.addView(injectorStatus);
        pickApk.setOnClickListener(v -> chooseInjectorFile(OPEN_INJECT_APK));
        pickZip.setOnClickListener(v -> chooseInjectorFile(OPEN_INJECT_ZIP));
        inject.setOnClickListener(v -> previewAndInject());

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
        Button filter = button("USER APPS");
        row.addView(filter);
        Button sort = button("A–Z");
        LinearLayout.LayoutParams sortP = new LinearLayout.LayoutParams(-2,-2);
        sortP.setMargins(dp(5),0,0,0);
        row.addView(sort,sortP);
        Button history = button("HISTORY");
        LinearLayout.LayoutParams historyP = new LinearLayout.LayoutParams(-2,-2);
        historyP.setMargins(dp(5),0,0,0);
        row.addView(history,historyP);
        history.setOnClickListener(v -> showHistory());
        Button refresh = button("↻");
        LinearLayout.LayoutParams refreshP = new LinearLayout.LayoutParams(dp(48),-2);
        refreshP.setMargins(dp(5),0,0,0);
        row.addView(refresh,refreshP);
        root.addView(row);
        refresh.setOnClickListener(v -> scanApps());
        filter.setOnClickListener(v -> { userAppsOnly = !userAppsOnly; filter.setText(userAppsOnly ? "USER APPS" : "ALL APPS"); renderApps(search.getText().toString()); });
        sort.setOnClickListener(v -> { largestFirst = !largestFirst; sort.setText(largestFirst ? "SIZE ↓" : "A–Z"); renderApps(search.getText().toString()); });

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

        TextView note = text("Single-package games are saved as .apk. Split games are saved as .apks. The metadata tool searches inside an APK archive for global-metadata.dat; it cannot retrieve files stored in protected app-private directories.",11,0xff7185a5);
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
        ArrayList<AppItem> display = new ArrayList<>();
        for (AppItem candidate : apps) {
            boolean system = (candidate.info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (userAppsOnly && system) continue;
            if (!candidate.label.toLowerCase(Locale.ROOT).contains(q) && !candidate.packageName.toLowerCase(Locale.ROOT).contains(q)) continue;
            display.add(candidate);
        }
        if (largestFirst) display.sort((a,b) -> Long.compare(b.size,a.size));
        else display.sort((a,b) -> a.label.compareToIgnoreCase(b.label));
        for (AppItem item : display) {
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
            card.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
                .setTitle(item.label)
                .setMessage("Package: " + item.packageName + "\nVersion: " + item.version + "\nInstalled APK size: " + formatSize(item.size) + "\nPackage type: " + (item.split ? "Split APK bundle" : "Single APK") + "\n\nAndroid only allows exporting APK paths readable by this app.")
                .setPositiveButton("SAVE APK", (d,w) -> chooseDestination(item))
                .setNegativeButton("CLOSE", null)
                .show());
        }
        if (shown == 0) {
            TextView empty = text(q.isEmpty() ? "No installed apps found." : "No matches. Try another game name.",13,0xff91a8c8);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0,dp(30),0,dp(30));
            list.addView(empty);
        }
        count.setText(shown+ (q.isEmpty() ? " games/apps" : " matching apps"));
    }

    private void showHistory() {
        String history = getPreferences(MODE_PRIVATE).getString("export_history", "");
        if (history.trim().isEmpty()) history = "No exports yet. Successfully saved APKs will appear here.";
        new android.app.AlertDialog.Builder(this)
            .setTitle("Export history")
            .setMessage(history)
            .setPositiveButton("CLOSE", (d,w) -> d.dismiss())
            .setNeutralButton("CLEAR", (d,w) -> getPreferences(MODE_PRIVATE).edit().remove("export_history").apply())
            .show();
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
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == CREATE_EXPORT && selected != null) {
            AppItem item = selected;
            status.setText("Saving "+item.label+"…");
            progress.setVisibility(View.VISIBLE);
            new Thread(() -> exportPackage(item,uri)).start();
        } else if (requestCode == OPEN_METADATA_APK) {
            metadataSource = uri;
            status.setText("Scanning selected APK for global-metadata.dat…");
            progress.setVisibility(View.VISIBLE);
            new Thread(() -> scanMetadataArchive(uri)).start();
        } else if (requestCode == SAVE_METADATA_FILE && extractedMetadata != null) {
            Uri destination = uri;
            progress.setVisibility(View.VISIBLE);
            status.setText("Saving global-metadata.dat…");
            new Thread(() -> saveMetadata(destination)).start();
        } else if (requestCode == OPEN_INJECT_APK) {
            injectApkUri = uri;
            injectorStatus.setText("APK selected. Now select a ZIP.");
        } else if (requestCode == OPEN_INJECT_ZIP) {
            injectZipUri = uri;
            injectorStatus.setText("ZIP selected. Tap PREVIEW & INJECT to inspect its contents.");
        } else if (requestCode == SAVE_INJECTED_APK) {
            progress.setVisibility(View.VISIBLE);
            status.setText("Building and signing modified APK…");
            new Thread(() -> buildInjectedApk(uri)).start();
        }
    }

    private void chooseInjectorFile(int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, request);
    }

    private void previewAndInject() {
        if (injectApkUri == null || injectZipUri == null) {
            injectorStatus.setText("Select both an APK and a ZIP first."); return;
        }
        progress.setVisibility(View.VISIBLE);
        injectorStatus.setText("Checking ZIP contents…");
        new Thread(() -> {
            String result;
            try {
                ArrayList<String> entries = new ArrayList<>();
                long total = 0; int countEntries = 0;
                try (InputStream raw = getContentResolver().openInputStream(injectZipUri);
                     java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new BufferedInputStream(raw))) {
                    if (raw == null) throw new IOException("Could not read ZIP.");
                    ZipEntry e;
                    while ((e=zin.getNextEntry()) != null) {
                        if (e.isDirectory()) continue;
                        String name = e.getName();
                        validateZipEntry(name);
                        long size = 0; byte[] buf = new byte[32768]; int n;
                        while ((n=zin.read(buf)) > 0) { size += n; total += n; if (size > 64L*1024*1024 || total > 256L*1024*1024) throw new IOException("ZIP exceeds the 256 MB safety limit."); }
                        if (isAllowedPayload(name)) { entries.add(name + "  (" + formatSize(size) + ")"); countEntries++; }
                        else entries.add(name + "  (skipped: protected/executable type)");
                        if (entries.size() > 500) throw new IOException("ZIP contains too many entries (limit 500).");
                    }
                }
                if (countEntries == 0) throw new IOException("No supported asset files found. Only non-executable assets are injected.");
                StringBuilder b = new StringBuilder("ZIP preview · ").append(countEntries).append(" supported files\n\n");
                for (String line : entries) b.append(line).append('\n');
                result = b.toString();
            } catch (Exception ex) { result = "ZIP check failed: " + safeError(ex); }
            final String shown = result;
            runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                injectorPreview = shown;
                android.app.AlertDialog.Builder dialog = new android.app.AlertDialog.Builder(this).setTitle("Injection preview").setMessage(shown)
                    .setPositiveButton(shown.startsWith("ZIP check failed") ? "CLOSE" : "CONTINUE", (d,w) -> { if (!shown.startsWith("ZIP check failed")) chooseInjectedDestination(); });
                dialog.show();
                injectorStatus.setText(shown.startsWith("ZIP check failed") ? shown : "Preview ready. Review the file list before continuing.");
            });
        }).start();
    }

    private void chooseInjectedDestination() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.putExtra(Intent.EXTRA_TITLE, "injected-signed.apk");
        startActivityForResult(intent, SAVE_INJECTED_APK);
    }

    private boolean isAllowedPayload(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        // This injector is intentionally data-only. Executable payloads and Android/Unity
        // runtime structures are never silently copied into a target application.
        if (lower.endsWith(".dex") || lower.endsWith(".so") || lower.endsWith(".apk") ||
            lower.endsWith(".apks") || lower.endsWith(".jar") || lower.endsWith(".class") ||
            lower.endsWith(".dll") || lower.endsWith(".cs") || lower.endsWith(".sh") ||
            lower.endsWith(".exe") || lower.endsWith(".bat") || lower.endsWith(".elf")) return false;
        if (lower.equals("androidmanifest.xml") || lower.startsWith("meta-inf/") ||
            lower.startsWith("lib/") || lower.startsWith("assets/il2cpp_data/") ||
            lower.startsWith("assets/bin/data/managed/") || lower.startsWith("assets/phantom-injected/")) return false;
        return true;
    }

    private void validateZipEntry(String name) throws IOException {
        if (name == null || name.length() == 0 || name.length() > 240 || name.startsWith("/") ||
            name.contains("\\") || name.indexOf('\0') >= 0 || name.matches("^[A-Za-z]:.*"))
            throw new IOException("Unsafe or excessively long ZIP path detected.");
        String normalized = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        if (normalized.length() == 0) throw new IOException("Invalid empty ZIP path.");
        String[] parts = normalized.split("/", -1);
        for (String part : parts) {
            if (part.equals("..") || part.equals(".") || part.length() == 0)
                throw new IOException("ZIP path traversal or empty path segment detected.");
        }
    }

    private String safeError(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private void buildInjectedApk(Uri destination) {
        String error = null;
        File unsigned = new File(getCacheDir(), "inject-unsigned.apk");
        File signed = new File(getCacheDir(), "inject-signed.apk");
        int injected = 0;
        long injectedBytes = 0;
        try {
            if (unsigned.exists()) unsigned.delete();
            if (signed.exists()) signed.delete();
            HashSet<String> existing = new HashSet<>();
            HashSet<String> zipSeen = new HashSet<>();
            boolean manifestFound = false;
            byte[] buffer = new byte[65536];

            InputStream sourceApk = getContentResolver().openInputStream(injectApkUri);
            if (sourceApk == null) throw new IOException("Could not open source APK.");
            try (InputStream apkRaw = new BufferedInputStream(sourceApk);
                 java.util.zip.ZipInputStream apkIn = new java.util.zip.ZipInputStream(apkRaw);
                 OutputStream fileOut = new BufferedOutputStream(new FileOutputStream(unsigned));
                 ZipOutputStream apkOut = new ZipOutputStream(fileOut)) {
                ZipEntry e;
                while ((e = apkIn.getNextEntry()) != null) {
                    String name = e.getName();
                    validateZipEntry(name);
                    if (existing.contains(name)) throw new IOException("Source APK contains duplicate entry: " + name);
                    if (name.equals("AndroidManifest.xml")) manifestFound = true;
                    if (isApkSignatureEntry(name)) { apkIn.closeEntry(); continue; }
                    ZipEntry copy = new ZipEntry(name);
                    if (e.getTime() > 0) copy.setTime(e.getTime());
                    apkOut.putNextEntry(copy);
                    int n;
                    while ((n = apkIn.read(buffer)) > 0) apkOut.write(buffer, 0, n);
                    apkOut.closeEntry();
                    existing.add(name);
                    apkIn.closeEntry();
                }
                if (!manifestFound) throw new IOException("Selected file is not a valid APK: AndroidManifest.xml is missing.");

                InputStream sourceZip = getContentResolver().openInputStream(injectZipUri);
                if (sourceZip == null) throw new IOException("Could not open selected ZIP.");
                try (InputStream zipRaw = new BufferedInputStream(sourceZip);
                     java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(zipRaw)) {
                    long total = 0;
                    int entries = 0;
                    while ((e = zin.getNextEntry()) != null) {
                        if (e.isDirectory()) { zin.closeEntry(); continue; }
                        validateZipEntry(e.getName());
                        String normalized = e.getName().toLowerCase(Locale.ROOT);
                        if (!zipSeen.add(normalized)) throw new IOException("ZIP contains duplicate file paths: " + e.getName());
                        if (++entries > 500) throw new IOException("ZIP entry limit exceeded (500 files).");
                        if (!isAllowedPayload(e.getName())) { zin.closeEntry(); continue; }
                        String target = "assets/phantom-injected/" + e.getName();
                        if (existing.contains(target)) throw new IOException("Target already exists in APK: " + target + ". Rename the ZIP path to avoid overwriting game assets.");
                        ZipEntry added = new ZipEntry(target);
                        if (e.getTime() > 0) added.setTime(e.getTime());
                        apkOut.putNextEntry(added);
                        int n;
                        long current = 0;
                        while ((n = zin.read(buffer)) > 0) {
                            current += n;
                            total += n;
                            if (current > 64L * 1024 * 1024 || total > 256L * 1024 * 1024)
                                throw new IOException("ZIP exceeds safety limits (64 MB per file / 256 MB total).");
                            apkOut.write(buffer, 0, n);
                        }
                        apkOut.closeEntry();
                        zin.closeEntry();
                        existing.add(target);
                        injected++;
                        injectedBytes += current;
                    }
                }
            }
            if (injected == 0) throw new IOException("No supported data files were found. Executable code, native libraries and Unity runtime files are intentionally skipped.");
            if (!unsigned.isFile() || unsigned.length() < 1024) throw new IOException("Rebuilt APK is unexpectedly small; refusing to sign it.");

            KeyStore ks = KeyStore.getInstance("PKCS12");
            try (InputStream keyIn = getAssets().open("injector-signing.p12")) {
                ks.load(keyIn, "PhantomLocalKey-2026".toCharArray());
            }
            String alias = ks.aliases().nextElement();
            PrivateKey key = (PrivateKey) ks.getKey(alias, "PhantomLocalKey-2026".toCharArray());
            Certificate cert = ks.getCertificate(alias);
            ArrayList<X509Certificate> certs = new ArrayList<>();
            certs.add((X509Certificate) cert);
            ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder("PhantomLocal", key, certs).build();
            new ApkSigner.Builder(Collections.singletonList(signer))
                .setInputApk(unsigned).setOutputApk(signed)
                .setV1SigningEnabled(true).setV2SigningEnabled(true).setV3SigningEnabled(true)
                .build().sign();

            // Verify the signed result before copying it to the user's chosen destination.
            ApkVerifier.Result verification = new ApkVerifier.Builder(signed).build().verify();
            if (!verification.isVerified()) {
                throw new IOException("APK signature verification failed: " + verification.getErrors());
            }
            if (!signed.isFile() || signed.length() == 0) throw new IOException("Signed output APK was not created.");
            try (InputStream in = new BufferedInputStream(new FileInputStream(signed));
                 OutputStream out = getContentResolver().openOutputStream(destination, "w")) {
                if (out == null) throw new IOException("Could not open output destination.");
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                out.flush();
            }
        } catch (Exception ex) {
            error = safeError(ex);
        } finally {
            if (unsigned.exists()) unsigned.delete();
            if (signed.exists()) signed.delete();
        }
        final String problem = error;
        final int addedCount = injected;
        final long addedBytes = injectedBytes;
        runOnUiThread(() -> {
            progress.setVisibility(View.GONE);
            if (problem == null) {
                String msg = "Built, signed and verified APK. Added " + addedCount + " data file(s), " + formatSize(addedBytes) + ".";
                status.setText(msg + " Original signing identity was replaced.");
                injectorStatus.setText("SUCCESS · " + msg + " Files are under assets/phantom-injected/. This does not execute plugins or modify game code.");
                new android.app.AlertDialog.Builder(this)
                    .setTitle("APK built successfully")
                    .setMessage(msg + "\n\nThe APK is signed with Phantom's local development key. It cannot update an installation signed by the original developer; uninstalling the original may be required. Back up game data first.")
                    .setPositiveButton("OK", null).show();
            } else {
                status.setText("Injector failed: " + problem);
                injectorStatus.setText("FAILED · " + problem);
            }
        });
    }

    private boolean isApkSignatureEntry(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("meta-inf/")) return false;
        return lower.endsWith(".rsa") || lower.endsWith(".dsa") || lower.endsWith(".ec") ||
            lower.endsWith(".sf") || lower.endsWith(".mf");
    }

    private void chooseMetadataApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent,OPEN_METADATA_APK);
    }

    private void scanMetadataArchive(Uri source) {
        File output = new File(getCacheDir(),"global-metadata.dat");
        String foundPath = null;
        long bytes = 0;
        try (InputStream raw = getContentResolver().openInputStream(source);
             java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(new BufferedInputStream(raw))) {
            if (raw == null) throw new IOException("Could not read the selected APK.");
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (!entry.isDirectory() && (name.equals("global-metadata.dat") || name.endsWith("/global-metadata.dat"))) {
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(output))) {
                        byte[] buffer = new byte[64*1024]; int n;
                        while ((n=zip.read(buffer)) > 0) { out.write(buffer,0,n); bytes += n; }
                    }
                    foundPath = name;
                    break;
                }
                zip.closeEntry();
            }
        } catch (Exception e) {
            final String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            runOnUiThread(() -> { progress.setVisibility(View.GONE); status.setText("APK scan failed: "+message); });
            return;
        }
        final String path = foundPath;
        final long size = bytes;
        runOnUiThread(() -> {
            progress.setVisibility(View.GONE);
            if (path == null) {
                status.setText("global-metadata.dat was not found inside this APK. It may be stored elsewhere or omitted from the package.");
                extractedMetadata = null;
                return;
            }
            extractedMetadata = output;
            status.setText("Found: "+path+" · "+formatSize(size)+". Choose where to save it.");
            Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            save.addCategory(Intent.CATEGORY_OPENABLE);
            save.setType("application/octet-stream");
            save.putExtra(Intent.EXTRA_TITLE,"global-metadata.dat");
            startActivityForResult(save,SAVE_METADATA_FILE);
        });
    }

    private void saveMetadata(Uri destination) {
        String error = null;
        try (InputStream in = new BufferedInputStream(new FileInputStream(extractedMetadata));
             OutputStream out = getContentResolver().openOutputStream(destination)) {
            if (out == null) throw new IOException("Could not open the selected save location.");
            byte[] buffer = new byte[64*1024]; int n;
            while ((n=in.read(buffer)) > 0) out.write(buffer,0,n);
        } catch (Exception e) { error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }
        final String problem = error;
        runOnUiThread(() -> {
            progress.setVisibility(View.GONE);
            status.setText(problem == null ? "Saved global-metadata.dat successfully." : "Metadata save failed: "+problem);
        });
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
            if (problem == null) {
                status.setText("Saved "+item.label+" successfully ("+total+" APK file"+(total==1?"":"s")+"). Last export is recorded in history.");
                String old = getPreferences(MODE_PRIVATE).getString("export_history", "");
                String line = item.label + " | " + item.packageName + " | " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.UK).format(new Date());
                getPreferences(MODE_PRIVATE).edit().putString("export_history", line + "\n" + old).apply();
            } else status.setText("Could not fully export "+item.label+": "+problem);
        });
    }
}
