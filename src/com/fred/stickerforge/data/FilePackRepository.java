package com.fred.stickerforge.data;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Guarda cada pacote em files/packs/<id>/ com um pack.json. */
public final class FilePackRepository implements PackRepository {
    private static final String META = "pack.json";
    private final File root;

    public FilePackRepository(Context ctx) {
        root = new File(ctx.getFilesDir(), "packs");
        root.mkdirs();
    }

    @Override public synchronized List<StickerPack> list() {
        List<StickerPack> out = new ArrayList<StickerPack>();
        File[] dirs = root.listFiles();
        if (dirs != null) for (File d : dirs) {
            StickerPack p = get(d.getName());
            if (p != null) out.add(p);
        }
        Collections.sort(out, new Comparator<StickerPack>() {
            @Override public int compare(StickerPack a, StickerPack b) { return a.id.compareTo(b.id); }
        });
        return out;
    }

    @Override public synchronized StickerPack get(String id) {
        if (!safe(id)) return null;
        File f = new File(new File(root, id), META);
        if (!f.exists()) return null;
        try {
            JSONObject o = new JSONObject(read(f));
            StickerPack p = new StickerPack(id, o.getString("name"), o.getString("publisher"), o.optBoolean("animated", false));
            p.version = o.optInt("version", 1);
            JSONArray arr = o.getJSONArray("stickers");
            for (int i = 0; i < arr.length(); i++) p.stickers.add(arr.getString(i));
            return p;
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    @Override public synchronized StickerPack create(String name, String publisher, boolean animated) throws IOException {
        String id = "pack_" + System.currentTimeMillis();
        new File(root, id).mkdirs();
        StickerPack p = new StickerPack(id, name, publisher, animated);
        save(p);
        return p;
    }

    @Override public synchronized void save(StickerPack p) throws IOException {
        try {
            JSONObject o = new JSONObject();
            o.put("name", p.name).put("publisher", p.publisher).put("version", p.version).put("animated", p.animated);
            o.put("stickers", new JSONArray(p.stickers));
            write(new File(new File(root, p.id), META), o.toString().getBytes("UTF-8"));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    @Override public synchronized void delete(String id) {
        if (!safe(id)) return;
        File dir = new File(root, id);
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) f.delete();
        dir.delete();
    }

    @Override public synchronized String addSticker(StickerPack p, byte[] webp) throws IOException {
        String name = "s_" + System.nanoTime() + ".webp";
        write(file(p.id, name), webp);
        p.stickers.add(name);
        p.version++;
        save(p);
        return name;
    }

    @Override public synchronized void removeSticker(StickerPack p, String name) throws IOException {
        if (p.stickers.remove(name)) {
            file(p.id, name).delete();
            p.version++;
            save(p);
        }
    }

    @Override public synchronized void setTray(StickerPack p, byte[] png) throws IOException {
        write(file(p.id, StickerPack.TRAY), png);
        p.version++;
        save(p);
    }

    @Override public File file(String packId, String fileName) {
        if (!safe(packId) || !safe(fileName)) throw new IllegalArgumentException("nome inválido");
        return new File(new File(root, packId), fileName);
    }

    /** Bloqueia path traversal vindo do ContentProvider. */
    private static boolean safe(String s) {
        return s != null && s.matches("[A-Za-z0-9_.\\-]+") && !s.contains("..");
    }

    private static String read(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } finally { in.close(); }
    }

    private static void write(File f, byte[] data) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        OutputStream out = new FileOutputStream(tmp);
        try { out.write(data); } finally { out.close(); }
        if (!tmp.renameTo(f)) throw new IOException("falha ao gravar " + f.getName());
    }
}
