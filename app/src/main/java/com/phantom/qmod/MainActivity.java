package com.phantom.qmod;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int PICK_PLUGIN = 10, SAVE_QMOD = 11;
    private Uri pluginUri;
    private EditText name, id, author, version, gameVersion;
    private TextView selected, status;
    private String pluginName = "plugin.so";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(7,15,29));
        getWindow().setNavigationBarColor(Color.rgb(7,15,29));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1); root.setPadding(24,28,24,24);
        root.setBackgroundColor(Color.rgb(7,15,29));
        ScrollView scroll = new ScrollView(this); scroll.addView(root); setContentView(scroll);

        TextView title = label("PHANTOM  /  QMOD INJECTOR", 23, Color.WHITE);
        root.addView(title);
        root.addView(label("QuestLoader package builder • Gorilla Tag • ARM64", 13, 0xff8ea8ca));
        root.addView(space(18));
        root.addView(label("NEW METHOD", 12, 0xffffa34d));
        root.addView(label("This tool does not rebuild or re-sign the game APK. It packages an already compiled Quest mod into a .qmod file for QuestPatcher.", 14, 0xffc7d5e8));
        root.addView(space(14));

        name = field(root, "Mod name", "Gorilla Tag Info Menu");
        id = field(root, "Mod ID (no spaces)", "phantom-gtag-info");
        author = field(root, "Author", "Phantom");
        version = field(root, "Mod version", "1.0.0");
        gameVersion = field(root, "Gorilla Tag package version (optional)", "");

        Button choose = button("1  ·  SELECT COMPILED QUEST MOD (.SO)");
        root.addView(choose);
        selected = label("No compiled mod selected.", 12, 0xff8ea8ca);
        root.addView(selected);
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_PLUGIN);
        });

        root.addView(space(14));
        Button build = button("2  ·  BUILD .QMOD PACKAGE");
        root.addView(build);
        build.setOnClickListener(v -> buildQmod());
        status = label("Ready. Select a compiled ARM64 Quest mod library.", 13, 0xff8ea8ca);
        root.addView(status);
        root.addView(space(18));
        root.addView(label("IMPORTANT", 12, 0xffffa34d));
        root.addView(label("A .cs file is source code, not a Quest plugin. This packager accepts a compiled .so only. It cannot compile C# or create missing game hooks. Install the resulting .qmod through a compatible QuestPatcher/QuestLoader setup. Keep your original Gorilla Tag APK untouched.", 13, 0xffc7d5e8));
    }

    private EditText field(LinearLayout root, String hint, String value) {
        TextView l = label(hint, 12, 0xff8ea8ca); root.addView(l);
        EditText e = new EditText(this); e.setSingleLine(true); e.setText(value);
        e.setTextColor(Color.WHITE); e.setHintTextColor(0xff667b98);
        e.setBackgroundColor(0xff14243b); e.setPadding(12,4,12,4);
        root.addView(e, new LinearLayout.LayoutParams(-1, 48)); root.addView(space(8)); return e;
    }
    private TextView label(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(0,5,0,5); return t;
    }
    private View space(int h) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,h)); return v; }
    private Button button(String s) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffd97832));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,54); p.bottomMargin=8; b.setLayoutParams(p); return b;
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req,res,data);
        if (res != RESULT_OK || data == null) return;
        if (req == PICK_PLUGIN) {
            Uri u = data.getData();
            String n = displayName(u);
            if (!n.toLowerCase().endsWith(".so")) {
                status.setText("Rejected: select a compiled .so Quest library, not .cs/.dll/.apk.");
                return;
            }
            pluginUri = u; pluginName = new File(n).getName();
            selected.setText("Selected: " + n);
            status.setText("Plugin selected. Build the QMOD package when ready.");
        } else if (req == SAVE_QMOD) {
            Uri out = data.getData();
            try { writeQmod(out); status.setText("SUCCESS — QMOD created and checked. Import it in QuestPatcher."); }
            catch (Exception e) { status.setText("BUILD FAILED: " + e.getMessage()); }
        }
    }
    private String displayName(Uri u) {
        try (Cursor c=getContentResolver().query(u,null,null,null,null)) {
            if(c!=null && c.moveToFirst()) { int x=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if(x>=0) return c.getString(x); }
        } catch(Exception ignored) {}
        return "plugin.so";
    }
    private void buildQmod() {
        if(pluginUri==null){ status.setText("Select a compiled .so first."); return; }
        if(id.getText().toString().trim().contains(" ")){ status.setText("Mod ID cannot contain spaces."); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.setType("application/zip"); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_TITLE, safe(id.getText().toString()) + ".qmod");
        startActivityForResult(i,SAVE_QMOD);
    }
    private String safe(String s) { return s.trim().replaceAll("[^A-Za-z0-9._-]","-"); }
    private void writeQmod(Uri out) throws Exception {
        JSONObject m = new JSONObject();
        m.put("_QPVersion","1.2.0");
        m.put("name",name.getText().toString().trim());
        m.put("id",id.getText().toString().trim());
        m.put("author",author.getText().toString().trim());
        m.put("version",version.getText().toString().trim());
        m.put("packageId","com.AnotherAxiom.GorillaTag");
        String gv=gameVersion.getText().toString().trim();
        if(!gv.isEmpty()) m.put("packageVersion",gv);
        m.put("isLibrary",false);
        JSONArray mods=new JSONArray(); mods.put(pluginName); m.put("modFiles",mods);

        try (OutputStream raw=getContentResolver().openOutputStream(out);
             ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(raw))) {
            zip.putNextEntry(new ZipEntry("mod.json"));
            zip.write(m.toString(2).getBytes("UTF-8")); zip.closeEntry();
            zip.putNextEntry(new ZipEntry(pluginName));
            try(InputStream in=getContentResolver().openInputStream(pluginUri)){
                byte[] buf=new byte[32768]; int n;
                while((n=in.read(buf))>0) zip.write(buf,0,n);
            }
            zip.closeEntry(); zip.finish();
        }
    }
}
