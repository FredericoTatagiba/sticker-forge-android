package com.fred.stickerforge.image;

import android.graphics.Bitmap;
import android.net.Uri;
import java.io.IOException;

/** Strategy: transforma um arquivo em figurinha (estática ou animada). */
public interface StickerFactory {
    interface Progress { void onStep(int done, int total); }

    final class Sticker {
        public final byte[] data; public final Bitmap preview;
        public Sticker(byte[] data, Bitmap preview) { this.data = data; this.preview = preview; }
    }

    Sticker create(Uri uri, BackgroundRemover remover, Progress progress) throws IOException;
}
