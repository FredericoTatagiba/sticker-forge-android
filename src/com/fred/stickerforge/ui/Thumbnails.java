package com.fred.stickerforge.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import java.io.File;

/** Cache de miniaturas reaproveitado pelos dois adapters. */
final class Thumbnails {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(80);
    private Thumbnails() {}

    static Bitmap load(File f) {
        String key = f.getPath() + "@" + f.lastModified();
        Bitmap b = CACHE.get(key);
        if (b == null && f.exists()) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = f.getName().endsWith(".png") ? 1 : 2;
            b = BitmapFactory.decodeFile(f.getPath(), o);
            if (b != null) CACHE.put(key, b);
        }
        return b;
    }
}
