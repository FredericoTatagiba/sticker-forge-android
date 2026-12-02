package com.fred.stickerforge.animation;

import android.graphics.Bitmap;
import java.io.Closeable;

/** Strategy: origem dos quadros de uma animação (GIF, vídeo...). */
public interface FrameSource extends Closeable {
    int durationMs();
    /** Quadro no instante pedido, ou null se não houver. */
    Bitmap frameAt(int timeMs);
}
