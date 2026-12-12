package com.phantom.qmod;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.util.zip.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class MainActivity extends Activity {
    private static final int PICK_PLUGIN=10, SAVE_QMOD=11;
    private Uri pluginUri;
    private String pluginName="";
    private EditText modName, modId, author, modVersion, gameVersion;
    private TextView fileInfo, status, stepLabel;
    private LinearLayout root;
    private int bg=Color.rgb(7,13,25), card=Color.rgb(17,29,48), accent=Color.rgb(236,126,48);
    private int text=Color.rgb(239,244,251), muted=Color.rgb(151,169,194);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        buildUi();
        if(!getPreferences(0).getBoolean("tutorial_seen",false)) showTutorial(true);
    }

    private void buildUi() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(20),dp(22),dp(20),dp(28)); root.setBackgroundColor(bg);
        scroll.addView(root); setContentView(scroll);

        TextView brand=txt("PHANTOM",27,text); brand.setTypeface(null,Typeface.BOLD); root.addView(brand);
        TextView sub=txt("QMOD STUDIO  /  QUEST EDITION",11,accent); sub.setLetterSpacing(.12f); root.addView(sub);
        root.addView(gap(18));
        LinearLayout hero=card();
        TextView h=txt("Build a Quest mod package",20,text); h.setTypeface(null,Typeface.BOLD); hero.addView(h);
        hero.addView(txt("Package a compiled ARM64 plugin as a .qmod. Your original game APK stays untouched.",14,muted));
        Button tutorial=button("HOW TO USE PHANTOM"); hero.addView(tutorial);
        tutorial.setOnClickListener(v->showTutorial(false));
        root.addView(hero);

        root.addView(section("01  ·  PLUGIN FILE"));
        LinearLayout pickCard=card();
        Button pick=button("CHOOSE COMPILED .SO"); pickCard.addView(pick);
        fileInfo=txt("No plugin selected",13,muted); pickCard.addView(fileInfo);
        pick.setOnClickListener(v->choosePlugin());
        root.addView(pickCard);

        root.addView(section("02  ·  PACKAGE DETAILS"));
        LinearLayout details=card();
        modName=field(details,"MOD NAME","Gorilla Tag Info Menu");
        modId=field(details,"MOD ID","phantom-gtag-info");
        author=field(details,"AUTHOR","Phantom");
        modVersion=field(details,"MOD VERSION","1.0.0");
        gameVersion=field(details,"GAME VERSION (OPTIONAL)","");
        root.addView(details);

        root.addView(section("03  ·  EXPORT"));
        Button build=button("BUILD QMOD PACKAGE"); root.addView(build);
        build.setOnClickListener(v->buildPackage());
        stepLabel=txt("Ready · choose a compiled ARM64 plugin to begin.",13,muted); root.addView(stepLabel);
        root.addView(gap(10));
        LinearLayout warning=card();
        warning.addView(txt("IMPORTANT",12,accent));
        warning.addView(txt("This app packages an existing native plugin. It does not compile C# source, patch Gorilla Tag, install a loader, or turn arbitrary ZIP files into executable mods.",13,muted));
        root.addView(warning);
    }

    private void choosePlugin() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,PICK_PLUGIN);
    }
    @Override protected void onActivityResult(int req,int res,Intent data) {
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null)return;
        if(req==PICK_PLUGIN) {
            Uri u=data.getData(); String n=displayName(u);
            try {
                validateArm64Elf(u);
                pluginUri=u; pluginName=new File(n).getName();
                fileInfo.setText("✓  "+n+"\\nValid ELF64 / AArch64 library");
                fileInfo.setTextColor(0xff75d6a0);
                stepLabel.setText("Plugin verified · ready to build.");
            } catch(Exception e) {
                pluginUri=null; pluginName="";
                fileInfo.setText("File rejected: "+e.getMessage()); fileInfo.setTextColor(0xffff8e82);
                stepLabel.setText("Choose a valid ARM64 .so plugin.");
            }
        } else if(req==SAVE_QMOD) {
            try { createQmod(data.getData()); stepLabel.setText("✓ QMOD saved. Import it using QuestPatcher."); }
            catch(Exception e) { stepLabel.setText("Export failed: "+e.getMessage()); }
        }
    }

    private void validateArm64Elf(Uri uri) throws Exception {
        String n=displayName(uri).toLowerCase();
        if(!n.endsWith(".so")) throw new Exception("Select a compiled .so, not .cs, .dll, .apk or ZIP.");
        byte[] h=new byte[20];
        try(InputStream in=getContentResolver().openInputStream(uri)) {
            if(in==null||in.read(h)!=h.length) throw new Exception("File is empty or unreadable.");
        }
        if((h[0]&255)!=0x7f||h[1]!='E'||h[2]!='L'||h[3]!='F') throw new Exception("Not a valid ELF library.");
        if((h[4]&255)!=2) throw new Exception("Plugin is not 64-bit.");
        if((h[5]&255)!=1) throw new Exception("Unsupported ELF byte order.");
        int machine=(h[18]&255)|((h[19]&255)<<8);
        if(machine!=183) throw new Exception("Wrong CPU architecture. Quest needs ARM64 / AArch64.");
    }

    private void buildPackage() {
        if(pluginUri==null){ stepLabel.setText("Select and verify a compiled ARM64 .so first."); return; }
        String n=modName.getText().toString().trim(), id=modId.getText().toString().trim(), a=author.getText().toString().trim(), v=modVersion.getText().toString().trim();
        if(n.isEmpty()||id.isEmpty()||a.isEmpty()||v.isEmpty()){ stepLabel.setText("Complete mod name, ID, author and version."); return; }
        if(id.matches(".*\\s+.*")){ stepLabel.setText("Mod ID cannot contain spaces."); return; }
        if(!v.matches("\\d+\\.\\d+\\.\\d+([+-][A-Za-z0-9.-]+)?")){ stepLabel.setText("Version must use SemVer, e.g. 1.0.0."); return; }
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/zip"); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_TITLE,id.replaceAll("[^A-Za-z0-9._-]","-")+".qmod");
        startActivityForResult(i,SAVE_QMOD);
    }

    private void createQmod(Uri output) throws Exception {
        JSONObject m=new JSONObject();
        m.put("_QPVersion","1.2.0"); m.put("name",modName.getText().toString().trim());
        m.put("id",modId.getText().toString().trim()); m.put("author",author.getText().toString().trim());
        m.put("version",modVersion.getText().toString().trim()); m.put("packageId","com.AnotherAxiom.GorillaTag");
        String gv=gameVersion.getText().toString().trim(); if(!gv.isEmpty())m.put("packageVersion",gv);
        m.put("isLibrary",false); JSONArray mods=new JSONArray(); mods.put(pluginName); m.put("modFiles",mods);
        File temp=File.createTempFile("phantom-qmod-",".qmod",getCacheDir());
        try(FileOutputStream f=new FileOutputStream(temp); ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(f))) {
            z.setLevel(Deflater.BEST_COMPRESSION);
            z.putNextEntry(new ZipEntry("mod.json")); z.write(m.toString(2).getBytes("UTF-8")); z.closeEntry();
            z.putNextEntry(new ZipEntry(pluginName));
            try(InputStream in=getContentResolver().openInputStream(pluginUri)) {
                byte[] b=new byte[32768]; int c; while((c=in.read(b))!=-1)z.write(b,0,c);
            }
            z.closeEntry();
        }
        verifyQmod(temp);
        try(InputStream in=new FileInputStream(temp); OutputStream out=getContentResolver().openOutputStream(output)) {
            if(out==null)throw new IOException("Could not open destination.");
            byte[] b=new byte[32768]; int c; while((c=in.read(b))!=-1)out.write(b,0,c); out.flush();
        } finally { temp.delete(); }
    }

    private void verifyQmod(File f) throws Exception {
        try(ZipFile z=new ZipFile(f)) {
            ZipEntry manifest=z.getEntry("mod.json"), lib=z.getEntry(pluginName);
            if(manifest==null||lib==null||z.size()!=2)throw new Exception("Package verification failed.");
            byte[] b=new byte[(int)manifest.getSize()];
            try(InputStream in=z.getInputStream(manifest)){ int off=0,n; while(off<b.length&&(n=in.read(b,off,b.length-off))>0)off+=n; if(off!=b.length)throw new Exception("Manifest read failed."); }
            JSONObject parsed=new JSONObject(new String(b,"UTF-8"));
            if(!parsed.has("_QPVersion")||!parsed.has("modFiles"))throw new Exception("Manifest is incomplete.");
        }
    }

    private String displayName(Uri u) {
        try(Cursor c=getContentResolver().query(u,null,null,null,null)){
            if(c!=null&&c.moveToFirst()){int k=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(k>=0)return c.getString(k);}
        }catch(Exception ignored){} return "plugin.so";
    }
    private LinearLayout card(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(dp(16),dp(15),dp(16),dp(15)); l.setBackgroundColor(card); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(6); l.setLayoutParams(p); return l; }
    private TextView section(String s){ TextView t=txt(s,12,accent); t.setTypeface(null,Typeface.BOLD); t.setPadding(0,dp(18),0,dp(8)); return t; }
    private EditText field(LinearLayout parent,String label,String val){
        parent.addView(txt(label,11,muted)); EditText e=new EditText(this); e.setSingleLine(true); e.setText(val); e.setTextColor(text); e.setHintTextColor(muted); e.setTextSize(14); e.setPadding(dp(12),0,dp(12),0); e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff48617f));
        parent.addView(e,new LinearLayout.LayoutParams(-1,dp(44))); parent.addView(gap(8)); return e;
    }
    private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(13); b.setTypeface(null,Typeface.BOLD); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent)); return b; }
    private TextView txt(String s,int size,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(0,dp(3),0,dp(3)); return t; }
    private View gap(int h){ View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h))); return v; }
    private int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density+.5f); }

    private void showTutorial(boolean first) {
        String message="WELCOME TO PHANTOM QMOD STUDIO\\n\\n1. Get a compiled Quest ARM64 mod library ending in .so. C# source files cannot be packaged directly.\\n\\n2. Tap CHOOSE COMPILED .SO. Phantom checks that it is a valid 64-bit AArch64 ELF library.\\n\\n3. Enter the mod name, unique ID, author and version.\\n\\n4. Tap BUILD QMOD PACKAGE and choose where to save it. Phantom verifies the archive and manifest.\\n\\n5. Open QuestPatcher, make sure Gorilla Tag is patched with a compatible loader, then import the .qmod from its Mods section.\\n\\nThis app does not patch or re-sign the game APK and cannot create a plugin from source code.";
        new AlertDialog.Builder(this).setTitle(first?"FIRST-TIME SETUP":"QUICK GUIDE").setMessage(message)
            .setCancelable(!first).setPositiveButton("GOT IT",(d,w)->getPreferences(0).edit().putBoolean("tutorial_seen",true).apply())
            .setNegativeButton(first?"SHOW AGAIN":"CLOSE", (d,w)->{if(first)showTutorial(true);}).show();
    }
}
