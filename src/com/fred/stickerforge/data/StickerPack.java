package com.fred.stickerforge.data;

import java.util.ArrayList;
import java.util.List;

/** Modelo do pacote. Sem lógica de I/O (SRP). */
public final class StickerPack {
    public static final int MIN = 3, MAX = 30;
    public static final String TRAY = "tray.png";

    public final String id;
    public String name;
    public String publisher;
    public int version = 1;
    /** Pacote animado (GIF/vídeo). O WhatsApp não aceita misturar animadas e estáticas. */
    public boolean animated;
    public final List<String> stickers = new ArrayList<String>();

    public StickerPack(String id, String name, String publisher, boolean animated) {
        this.id = id; this.name = name; this.publisher = publisher; this.animated = animated;
    }

    public boolean isFull() { return stickers.size() >= MAX; }
    public boolean isPublishable() { return stickers.size() >= MIN && stickers.size() <= MAX; }
}
