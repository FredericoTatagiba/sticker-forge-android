package com.fred.stickerforge.animation;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Movie;
import java.io.IOException;

/** Renderiza GIF com android.graphics.Movie (disponível desde a API 1). */
@SuppressWarnings("deprecation")
final class GifFrameSource implements FrameSource {
    private final Movie movie;

    GifFrameSource(byte[] gif) throws IOException {
        movie = Movie.decodeByteArray(gif, 0, gif.length);
        if (movie == null || movie.width() <= 0 || movie.height() <= 0) throw new IOException("GIF inválido");
    }

    @Override public int durationMs() { return movie.duration() > 0 ? movie.duration() : 1000; }

    @Override public Bitmap frameAt(int timeMs) {
        Bitmap b = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888);
        movie.setTime(timeMs % durationMs());
        movie.draw(new Canvas(b), 0, 0);
        return b;
    }

    @Override public void close() {}
}
