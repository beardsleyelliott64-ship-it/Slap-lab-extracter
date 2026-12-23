package com.phantom.questpatcher;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import com.getcapacitor.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

@CapacitorPlugin(name = "DeviceBridge")
public class DeviceBridgePlugin extends Plugin {
  private String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }
  private String arg(PluginCall call, String key, String fallback) { String v = call.getString(key); return v == null ? fallback : v; }
  private String[] run(String command, boolean root) {
    try {
      Process p = new ProcessBuilder(root ? new String[]{"su", "-c", command} : new String[]{"/system/bin/sh", "-c", command}).redirectErrorStream(true).start();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      InputStream in = p.getInputStream(); byte[] buf = new byte[4096]; int n;
      while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
      if (!p.waitFor(12, TimeUnit.SECONDS)) { p.destroyForcibly(); return new String[]{"124", "Command timed out"}; }
      return new String[]{String.valueOf(p.exitValue()), out.toString("UTF-8").trim()};
    } catch (Exception e) { return new String[]{"1", e.getMessage() == null ? "Command failed" : e.getMessage()}; }
  }
  private String[] runBest(String command) { String[] r=run(command,false); return "0".equals(r[0]) ? r : run(command,true); }
  private String iconData(Drawable drawable) {
    try {
      int size = 96; Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
      Canvas canvas = new Canvas(bitmap); drawable.setBounds(0, 0, size, size); drawable.draw(canvas);
      ByteArrayOutputStream out = new ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.PNG, 90, out); bitmap.recycle();
      return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    } catch (Exception ignored) { return ""; }
  }
  @PluginMethod public void checkRoot(PluginCall call) {
    String[] r=run("id",true); JSObject o=new JSObject(); o.put("rooted", "0".equals(r[0]) && r[1].contains("uid=0")); o.put("output",r[1]); call.resolve(o);
  }
  @PluginMethod public void getInstalledApps(PluginCall call) {
    try {
      PackageManager pm=getContext().getPackageManager();
      List<ApplicationInfo> apps=pm.getInstalledApplications(PackageManager.GET_META_DATA);
      Collections.sort(apps,(a,b)->pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
      JSArray arr=new JSArray();
      for(ApplicationInfo a:apps){
        JSObject item=new JSObject(); String label=pm.getApplicationLabel(a).toString();
        item.put("label",label); item.put("packageName",a.packageName); item.put("sourceDir",a.sourceDir == null ? "" : a.sourceDir);
        item.put("systemApp",(a.flags & ApplicationInfo.FLAG_SYSTEM)!=0);
        try { item.put("icon",iconData(pm.getApplicationIcon(a))); } catch(Exception ignored) { item.put("icon",""); }
        arr.put(item);
      }
      JSObject o=new JSObject();o.put("apps",arr);call.resolve(o);
    } catch(Exception e){call.reject("App discovery failed: "+e.getMessage());}
  }
  @PluginMethod public void runDiagnostic(PluginCall call) {
    String command=arg(call,"command","");
    Set<String> allowed=new HashSet<>(Arrays.asList("id","whoami","getprop ro.product.model","getprop ro.build.version.release","getprop ro.build.version.sdk","pm list packages","df -h","mount","pwd"));
    if(!allowed.contains(command)){call.reject("Command is not allowlisted");return;}
    String[] r=runBest(command);JSObject o=new JSObject();o.put("output",r[1]);o.put("exitCode",Integer.parseInt(r[0]));o.put("usedRoot",r[1].contains("uid=0"));call.resolve(o);
  }
  @PluginMethod public void listFiles(PluginCall call) {
    String path=arg(call,"path","/sdcard");if(!path.startsWith("/")||path.contains("\u0000")){call.reject("Invalid path");return;}
    String command="test -d "+quote(path)+" && ls -1Ap "+quote(path);
    String[] r=run(command,false);boolean usedRoot=false;
    if(!"0".equals(r[0])){r=run(command,true);usedRoot="0".equals(r[0]);}
    if(!"0".equals(r[0])){call.reject("Directory unavailable or permission denied: "+path+" ("+r[1]+")");return;}
    JSArray arr=new JSArray();for(String line:r[1].split("\\r?\\n")){if(line.trim().isEmpty())continue;boolean dir=line.endsWith("/");String name=dir?line.substring(0,line.length()-1):line;if(name.equals(".")||name.equals(".."))continue;JSObject item=new JSObject();item.put("name",name);item.put("path",path.replaceAll("/$","")+"/"+name);item.put("directory",dir);arr.put(item);}
    JSObject o=new JSObject();o.put("path",path);o.put("entries",arr);o.put("usedRoot",usedRoot);call.resolve(o);
  }
  @PluginMethod public void createFolder(PluginCall call) {
    String parent=arg(call,"path","/sdcard"),name=arg(call,"name","");if(name.trim().isEmpty()||name.contains("/")||name.equals(".")||name.equals("..")){call.reject("Invalid folder name");return;}
    String[] r=runBest("mkdir -p "+quote(parent.replaceAll("/$","")+"/"+name));JSObject o=new JSObject();o.put("ok","0".equals(r[0]));o.put("output",r[1]);call.resolve(o);
  }
  @PluginMethod public void deletePath(PluginCall call) {
    String path=arg(call,"path","");if(!path.startsWith("/")||path.equals("/")||path.equals("/sdcard")||path.equals("/storage/emulated/0")){call.reject("Refusing unsafe delete target");return;}
    String[] r=runBest("rm -rf -- "+quote(path));JSObject o=new JSObject();o.put("ok","0".equals(r[0]));o.put("output",r[1]);call.resolve(o);
  }
  @PluginMethod public void uploadFile(PluginCall call) {
    String parent=arg(call,"path","/sdcard/Download"),name=arg(call,"name","upload.bin"),data=arg(call,"dataBase64","");if(name.trim().isEmpty()||name.contains("/")||name.equals(".")||name.equals("..")){call.reject("Invalid filename");return;}
    try {byte[] bytes=Base64.decode(data,Base64.DEFAULT);File target=new File(parent,name);boolean ok=false;String output="";try{File p=target.getParentFile();if(p!=null)p.mkdirs();FileOutputStream f=new FileOutputStream(target);f.write(bytes);f.close();ok=true;output="Uploaded";}catch(Exception ignored){}
      if(!ok){String encoded=Base64.encodeToString(bytes,Base64.NO_WRAP);String[] r=run("mkdir -p "+quote(parent)+" && echo "+quote(encoded)+" | base64 -d > "+quote(target.getAbsolutePath()),true);ok="0".equals(r[0]);output=r[1];}
      JSObject o=new JSObject();o.put("ok",ok);o.put("output",output);call.resolve(o);
    }catch(Exception e){call.reject("Upload failed: "+e.getMessage());}
  }
}
