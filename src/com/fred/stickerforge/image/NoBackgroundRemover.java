package com.fred.stickerforge.image;

import android.graphics.Bitmap;

public final class NoBackgroundRemover implements BackgroundRemover {
    @Override public Bitmap apply(Bitmap src) { return src; }
}
