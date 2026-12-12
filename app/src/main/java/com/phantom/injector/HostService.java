package com.phantom.injector;
import android.app.Service;
import android.content.Intent;
import android.os.*;

/** Isolates plugin code: a crash kills only this ":host" process. */
public class HostService extends Service {
    static native String load(String path);
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        ResultReceiver out = i.getParcelableExtra("out");
        String result = "OK";
        try {
            System.loadLibrary("phantomloader");
            for (String path : i.getStringArrayExtra("libs")) {
                String r = load(path);
                result = r;
                if (!r.startsWith("OK")) break;
            }
        } catch (Throwable t) { result = "ERROR " + t.getMessage(); }
        Bundle b = new Bundle();
        b.putString("result", result);
        out.send(0, b);
        new Handler(Looper.getMainLooper()).postDelayed(() -> android.os.Process.killProcess(android.os.Process.myPid()), 500);
        return START_NOT_STICKY;
    }
}
