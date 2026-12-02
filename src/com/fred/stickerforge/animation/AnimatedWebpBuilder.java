package com.fred.stickerforge.animation;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Builder de WebP animado em Java puro (sem libwebp).
 * Recebe quadros já codificados como WebP estático (saída do Bitmap.compress)
 * e monta o container RIFF: VP8X + ANIM + N x ANMF.
 * Especificação: https://developers.google.com/speed/webp/docs/riff_container
 */
public final class AnimatedWebpBuilder {
    private final int width, height;
    private final List<byte[]> frames = new ArrayList<byte[]>();
    private final List<Integer> durations = new ArrayList<Integer>();
    private int loopCount = 0; // 0 = infinito

    public AnimatedWebpBuilder(int width, int height) {
        this.width = width; this.height = height;
    }

    public AnimatedWebpBuilder loop(int count) { loopCount = count; return this; }

    /** @param stillWebp WebP estático do mesmo tamanho do canvas. */
    public AnimatedWebpBuilder addFrame(byte[] stillWebp, int durationMs) throws IOException {
        frames.add(extractImageChunks(stillWebp));
        durations.add(Math.max(8, durationMs)); // WhatsApp: mínimo 8 ms por quadro
        return this;
    }

    public int frameCount() { return frames.size(); }

    public byte[] build() throws IOException {
        if (frames.isEmpty()) throw new IOException("animação sem quadros");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(new byte[]{ 'W', 'E', 'B', 'P' });

        byte[] vp8x = new byte[10];
        vp8x[0] = 0x10 | 0x02; // alpha + animação
        put24(vp8x, 4, width - 1);
        put24(vp8x, 7, height - 1);
        chunk(body, "VP8X", vp8x);

        byte[] anim = new byte[6]; // fundo transparente (BGRA 0) + loop
        anim[4] = (byte) (loopCount & 0xFF);
        anim[5] = (byte) ((loopCount >> 8) & 0xFF);
        chunk(body, "ANIM", anim);

        for (int i = 0; i < frames.size(); i++) {
            byte[] data = frames.get(i);
            byte[] anmf = new byte[16 + data.length];
            // offset X/Y = 0
            put24(anmf, 6, width - 1);
            put24(anmf, 9, height - 1);
            put24(anmf, 12, durations.get(i));
            anmf[15] = 0x02; // sem blending, sem dispose: cada quadro cobre o canvas inteiro
            System.arraycopy(data, 0, anmf, 16, data.length);
            chunk(body, "ANMF", anmf);
        }

        byte[] b = body.toByteArray();
        ByteArrayOutputStream out = new ByteArrayOutputStream(b.length + 8);
        out.write(new byte[]{ 'R', 'I', 'F', 'F' });
        out.write(le32(b.length));
        out.write(b);
        return out.toByteArray();
    }

    /** Devolve os chunks de imagem (ALPH + VP8, ou VP8L, ou VP8) do WebP estático. */
    static byte[] extractImageChunks(byte[] webp) throws IOException {
        if (webp.length < 20 || !tag(webp, 0, "RIFF") || !tag(webp, 8, "WEBP"))
            throw new IOException("quadro não é WebP");
        ByteArrayOutputStream out = new ByteArrayOutputStream(webp.length);
        int pos = 12;
        while (pos + 8 <= webp.length) {
            String id = new String(webp, pos, 4, "US-ASCII");
            int size = (webp[pos + 4] & 0xFF) | (webp[pos + 5] & 0xFF) << 8
                     | (webp[pos + 6] & 0xFF) << 16 | (webp[pos + 7] & 0xFF) << 24;
            int padded = size + (size & 1);
            if (size < 0 || pos + 8 + size > webp.length) throw new IOException("WebP corrompido");
            if (id.equals("ALPH") || id.equals("VP8 ") || id.equals("VP8L"))
                out.write(webp, pos, Math.min(8 + padded, webp.length - pos));
            pos += 8 + padded;
        }
        if (out.size() == 0) throw new IOException("WebP sem dados de imagem");
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String id, byte[] data) throws IOException {
        out.write(id.getBytes("US-ASCII"));
        out.write(le32(data.length));
        out.write(data);
        if ((data.length & 1) == 1) out.write(0);
    }

    private static boolean tag(byte[] b, int off, String t) {
        for (int i = 0; i < 4; i++) if (b[off + i] != t.charAt(i)) return false;
        return true;
    }

    private static void put24(byte[] b, int off, int v) {
        b[off] = (byte) v; b[off + 1] = (byte) (v >> 8); b[off + 2] = (byte) (v >> 16);
    }

    private static byte[] le32(int v) {
        return new byte[]{ (byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24) };
    }
}
