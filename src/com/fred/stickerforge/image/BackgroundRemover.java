package com.fred.stickerforge.image;

import android.graphics.Bitmap;

/** Strategy: troque o algoritmo de remoção de fundo sem mexer no processador (OCP). */
public interface BackgroundRemover {
    Bitmap apply(Bitmap src);
}
