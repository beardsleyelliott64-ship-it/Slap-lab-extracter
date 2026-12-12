package com.phantom.injector;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.json.*;

/** Parses, validates and stores a QMOD. */
final class Qmod {
    static final String GAME = "com.AnotherAxiom.GorillaTag";
    JSONObject meta;
    final Map<String, byte[]> libs = new LinkedHashMap<>(); // load order

    static Qmod read(InputStream in) throws Exception {
        Map<String, byte[]> files = new HashMap<>();
        long total = 0;
        try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(in))) {
            ZipEntry e; int count = 0; byte[] buf = new byte[8192];
            while ((e = z.getNextEntry()) != null) {
                if (++count > 100) fail("Too many files in archive");
                ByteArrayOutputStream out = new ByteArrayOutputStream(); int n;
                while ((n = z.read(buf)) != -1) {
                    if ((total += n) > 40 * 1024 * 1024) fail("Archive is larger than 40 MB unpacked");
                    out.write(buf, 0, n);
                }
                files.put(e.getName(), out.toByteArray());
            }
        }
        if (!files.containsKey("mod.json")) fail("mod.json is missing (or not a ZIP archive)");
        Qmod q = new Qmod();
        q.meta = new JSONObject(new String(files.get("mod.json"), "UTF-8"));
        if (!q.meta.optString("id").matches("[A-Za-z0-9_-][A-Za-z0-9._-]*")) fail("Missing or unsafe mod id");
        if (q.meta.optString("name").isEmpty()) fail("Missing mod name");
        if (!GAME.equals(q.meta.optString("packageId"))) fail("packageId does not target Gorilla Tag");
        if (q.meta.optString("_QPVersion").isEmpty()) fail("Missing _QPVersion");
        JSONArray deps = q.meta.optJSONArray("dependencies");
        if (deps != null && deps.length() > 0) fail("Has dependencies, which Phantom cannot resolve yet");
        for (String key : new String[]{"libraryFiles", "modFiles"}) {
            JSONArray a = q.meta.optJSONArray(key);
            for (int i = 0; a != null && i < a.length(); i++) {
                String name = a.getString(i);
                byte[] so = files.get(name);
                if (!name.matches("[A-Za-z0-9_+-][A-Za-z0-9._+-]*\\.so")) fail("Unsafe library name: " + name);
                if (so == null) fail("Missing file: " + name);
                if (so.length < 20 || so[0] != 0x7f || so[1] != 'E' || so[2] != 'L' || so[3] != 'F'
                        || so[4] != 2 || so[5] != 1 || (so[18] & 255) != 183 || so[19] != 0)
                    fail(name + " is not an ARM64 ELF library");
                q.libs.put(name, so);
            }
        }
        if (q.libs.isEmpty()) fail("No libraries listed");
        return q;
    }

    void install(File root) throws Exception {
        File dir = new File(root, meta.getString("id"));
        remove(dir);
        if (!dir.mkdirs()) fail("Could not create plugin folder");
        try {
            for (Map.Entry<String, byte[]> l : libs.entrySet()) {
                File f = new File(dir, l.getKey());
                write(f, l.getValue());
                if (!f.setReadOnly()) fail("Could not lock library");
            }
            write(new File(dir, "mod.json"), meta.toString().getBytes("UTF-8")); // written last
        } catch (Exception e) { remove(dir); throw e; }
    }
    static void write(File f, byte[] data) throws IOException {
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(data); }
    }
    static void remove(File dir) {
        File[] all = dir.listFiles();
        if (all != null) for (File f : all) f.delete();
        dir.delete();
    }
    static void fail(String why) throws IOException { throw new IOException(why); }
}
