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
import java.util.*;

public class MainActivity extends Activity {
    static final int PICK=10, SAVE=11;
    Uri pluginUri; String pluginName="";
    EditText modName, modId, author, modVersion, gameVersion;
    TextView fileState, buildState;
    LinearLayout page;
    final int bg=0xff070d19, panel=0xff101d31, panel2=0xff172943, orange=0xffff914d;
    final int white=0xfff4f7fc, muted=0xff9eb0c8, green=0xff6ce0a0, red=0xffff817c;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        page=new LinearLayout(this); page.setOrientation(1); page.setPadding(dp(18),dp(20),dp(18),dp(26)); page.setBackgroundColor(bg);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(page); setContentView(scroll);
        render();
        if(!getPreferences(0).getBoolean("tour",false)) showTour(0);
    }

    void render() {
        page.removeAllViews();
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setOrientation(0);
        TextView logo=label("P",25,white); logo.setGravity(Gravity.CENTER); logo.setBackground(round(orange,dp(13))); top.addView(logo,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout names=new LinearLayout(this); names.setOrientation(1); names.setPadding(dp(12),0,0,0);
        TextView brand=label("PHANTOM",21,white); brand.setTypeface(null,Typeface.BOLD); names.addView(brand);
        names.addView(label("QMOD STUDIO     •     QUEST",10,orange)); top.addView(names,new LinearLayout.LayoutParams(0,-2,1));
        TextView version=label("v4.0",11,muted); top.addView(version); page.addView(top);
        page.addView(space(18));

        LinearLayout hero=box();
        hero.addView(label("YOUR MOD. YOUR BUILD.",11,orange));
        TextView headline=label("Gorilla Tag\nPlugin Builder",26,white); headline.setTypeface(null,Typeface.BOLD); hero.addView(headline);
        hero.addView(label("Build a QuestLoader-ready package without touching or re-signing the game APK.",13,muted));
        page.addView(hero);
        page.addView(space(10));

        LinearLayout status=box(); status.setOrientation(0); status.setGravity(Gravity.CENTER_VERTICAL);
        View dot=new View(this); dot.setBackground(round(pluginUri==null?orange:green,dp(20))); status.addView(dot,new LinearLayout.LayoutParams(dp(9),dp(9)));
        TextView state=label(pluginUri==null?"  NO PLUGIN SELECTED":"  PLUGIN READY",11,pluginUri==null?orange:green); state.setTypeface(null,Typeface.BOLD); status.addView(state);
        View spacer=new View(this); status.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        TextView help=label("GUIDE  ↗",11,white); status.addView(help); help.setOnClickListener(v->showTour(0));
        page.addView(status);

        page.addView(section("01","PLUGIN LIBRARY"));
        LinearLayout picker=box();
        TextView fileTitle=label(pluginUri==null?"Choose your compiled plugin":"Selected plugin",15,white); fileTitle.setTypeface(null,Typeface.BOLD); picker.addView(fileTitle);
        fileState=label(pluginUri==null?"A native ARM64 .so built for QuestLoader.":"✓  "+pluginName,12,pluginUri==null?muted:green); picker.addView(fileState);
        Button choose=action(pluginUri==null?"BROWSE PLUGIN  →":"CHANGE PLUGIN"); picker.addView(choose); choose.setOnClickListener(v->pickPlugin());
        page.addView(picker);

        page.addView(section("02","MOD DETAILS"));
        LinearLayout details=box();
        modName=input(details,"Display name","Gorilla Tag Info Menu");
        modId=input(details,"Unique mod ID","phantom-gtag-info");
        author=input(details,"Author","Phantom");
        modVersion=input(details,"Version","1.0.0");
        gameVersion=input(details,"Target game version (optional)","");
        page.addView(details);

        page.addView(section("03","BUILD & EXPORT"));
        Button build=action("BUILD QMOD PACKAGE  →"); page.addView(build); build.setOnClickListener(v->build());
        buildState=label("Waiting for a compatible compiled plugin.",12,muted); page.addView(buildState);
        page.addView(space(12));
        LinearLayout note=box(); note.addView(label("WHAT THIS BUILDER DOES",11,orange));
        note.addView(label("✓ Validates ARM64 ELF plugin files\n✓ Creates mod.json and .qmod archive\n✓ Checks archive contents before export\n✓ Leaves Gorilla Tag APK untouched",13,muted));
        page.addView(note);
        page.addView(space(10));
        TextView foot=label("PHANTOM  /  BUILT FOR QUEST",10,0xff657b98); foot.setGravity(Gravity.CENTER); page.addView(foot);
    }

    void pickPlugin() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,PICK);
    }
    @Override protected void onActivityResult(int r,int c,Intent d) {
        super.onActivityResult(r,c,d); if(c!=RESULT_OK||d==null)return;
        if(r==PICK) {
            Uri u=d.getData(); String n=displayName(u);
            try { checkElf(u,n); pluginUri=u; pluginName=new File(n).getName(); render(); buildState.setText("Plugin verified. Ready to package."); buildState.setTextColor(green); }
            catch(Exception e) { pluginUri=null; render(); fileState.setText("Rejected: "+e.getMessage()); fileState.setTextColor(red); }
        } else if(r==SAVE) {
            try { writePackage(d.getData()); buildState.setText("✓  QMOD built, verified and saved."); buildState.setTextColor(green); }
            catch(Exception e) { buildState.setText("Build failed: "+e.getMessage()); buildState.setTextColor(red); }
        }
    }
    void checkElf(Uri u,String n)throws Exception {
        if(!n.toLowerCase().endsWith(".so"))throw new Exception("Choose a compiled .so, not .cs, .dll, .apk or ZIP.");
        byte[] h=new byte[20]; try(InputStream in=getContentResolver().openInputStream(u)){if(in==null||in.read(h)!=20)throw new Exception("Empty/unreadable file.");}
        if((h[0]&255)!=127||h[1]!='E'||h[2]!='L'||h[3]!='F')throw new Exception("Not an ELF library.");
        if((h[4]&255)!=2)throw new Exception("Not 64-bit.");
        if((h[5]&255)!=1)throw new Exception("Unsupported byte order.");
        int machine=(h[18]&255)|((h[19]&255)<<8); if(machine!=183)throw new Exception("Wrong architecture. Quest needs ARM64/AArch64.");
    }
    void build() {
        if(pluginUri==null){buildState.setText("Choose a compiled ARM64 .so first.");buildState.setTextColor(orange);return;}
        String id=modId.getText().toString().trim(), v=modVersion.getText().toString().trim();
        if(modName.getText().toString().trim().isEmpty()||id.isEmpty()||author.getText().toString().trim().isEmpty()){buildState.setText("Complete all required details.");return;}
        if(id.matches(".*\\s+.*")){buildState.setText("Mod ID cannot contain spaces.");return;}
        if(!v.matches("\\d+\\.\\d+\\.\\d+([+-][A-Za-z0-9.-]+)?")){buildState.setText("Use version format 1.0.0.");return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/zip");i.addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_TITLE,id.replaceAll("[^A-Za-z0-9._-]","-")+".qmod");startActivityForResult(i,SAVE);
    }
    void writePackage(Uri out)throws Exception {
        JSONObject m=new JSONObject();m.put("_QPVersion","1.2.0");m.put("name",modName.getText().toString().trim());m.put("id",modId.getText().toString().trim());
        m.put("author",author.getText().toString().trim());m.put("version",modVersion.getText().toString().trim());m.put("packageId","com.AnotherAxiom.GorillaTag");
        String gv=gameVersion.getText().toString().trim();if(!gv.isEmpty())m.put("packageVersion",gv);
        m.put("isLibrary",false);JSONArray arr=new JSONArray();arr.put(pluginName);m.put("modFiles",arr);
        File tmp=File.createTempFile("phantom-",".qmod",getCacheDir());
        try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) {
            z.setLevel(Deflater.BEST_COMPRESSION);z.putNextEntry(new ZipEntry("mod.json"));z.write(m.toString(2).getBytes("UTF-8"));z.closeEntry();
            z.putNextEntry(new ZipEntry(pluginName));try(InputStream in=getContentResolver().openInputStream(pluginUri)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)z.write(b,0,n);}z.closeEntry();
        }
        try(ZipFile z=new ZipFile(tmp)){if(z.getEntry("mod.json")==null||z.getEntry(pluginName)==null||z.size()!=2)throw new Exception("Archive check failed.");}
        try(InputStream in=new FileInputStream(tmp);OutputStream o=getContentResolver().openOutputStream(out)){if(o==null)throw new Exception("Cannot write destination.");byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)o.write(b,0,n);o.flush();}finally{tmp.delete();}
    }
    String displayName(Uri u){try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int x=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(x>=0)return c.getString(x);}}catch(Exception ignored){}return "plugin.so";}

    void showTour(int start) {
        final String[] titles={"FIRST — GET THE LOADER","SECOND — BUILD YOUR PLUGIN","THIRD — PACKAGE IT","FOURTH — INSTALL"};
        final String[] desc={
          "QuestLoader is the runtime that loads native Quest mods. Install/patch Gorilla Tag with a compatible QuestPatcher setup first. Phantom does not patch the game.",
          "A Quest mod needs a compiled ARM64 .so library with QuestLoader exports. C# source, PC .dll files and random ZIPs are not runnable Quest plugins. This project includes a native starter and GitHub build workflow, not a finished game-specific menu.",
          "Tap BROWSE PLUGIN, select the built ARM64 .so, fill in the mod details, then tap BUILD QMOD PACKAGE. Phantom checks the ELF architecture and writes the QMOD manifest.",
          "Open QuestPatcher, go to Mods, choose Browse/Import, and select the .qmod you exported. The game must already be patched with the matching loader. Keep the original APK backed up."
        };
        final int[] step={start};
        AlertDialog dialog=new AlertDialog.Builder(this).create();
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(dp(22),dp(22),dp(22),dp(18));layout.setBackgroundColor(panel);
        TextView eyebrow=label("PHANTOM QUICK START     •     0"+(step[0]+1)+"/04",11,orange);layout.addView(eyebrow);
        TextView title=label(titles[step[0]],20,white);title.setTypeface(null,Typeface.BOLD);title.setPadding(0,dp(12),0,dp(8));layout.addView(title);
        TextView arrow=label("①   ━━━━━━━━▶   ②   ━━━━━━━━▶   ③   ━━━━━━━━▶   ④",11,orange);layout.addView(arrow);
        TextView body=label(desc[step[0]],14,muted);body.setPadding(0,dp(16),0,dp(18));layout.addView(body);
        TextView hint=label("FOLLOW THE STEPS IN ORDER  ↓",10,green);layout.addView(hint);
        LinearLayout buttons=new LinearLayout(this);buttons.setGravity(Gravity.END);
        Button next=action("NEXT  →");buttons.addView(next);layout.addView(buttons);
        dialog.setView(layout);dialog.setCancelable(false);dialog.show();
        next.setOnClickListener(v->{step[0]++;if(step[0]>=4){getPreferences(0).edit().putBoolean("tour",true).apply();dialog.dismiss();return;}
            eyebrow.setText("PHANTOM QUICK START     •     0"+(step[0]+1)+"/04");title.setText(titles[step[0]]);body.setText(desc[step[0]]);
            next.setText(step[0]==3?"FINISH  ✓":"NEXT  →");});
    }
    LinearLayout box(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(15),dp(16),dp(15));l.setBackground(round(panel,dp(17)));return l;}
    TextView section(String n,String s){TextView t=label(n+"   /   "+s,11,orange);t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(18),0,dp(9));return t;}
    EditText input(LinearLayout p,String title,String value){p.addView(label(title.toUpperCase(),10,muted));EditText e=new EditText(this);e.setText(value);e.setSingleLine(true);e.setTextColor(white);e.setTextSize(14);e.setPadding(dp(12),0,dp(12),0);e.setBackground(round(panel2,dp(9)));p.addView(e,new LinearLayout.LayoutParams(-1,dp(44)));p.addView(space(9));return e;}
    Button action(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xff111827);b.setTextSize(12);b.setTypeface(null,Typeface.BOLD);b.setAllCaps(false);b.setBackground(round(orange,dp(11)));return b;}
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(3),0,dp(3));return t;}
    View space(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));return v;}
    android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
}
