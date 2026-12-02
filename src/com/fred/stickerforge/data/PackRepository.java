package com.fred.stickerforge.data;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Abstração de persistência (DIP): UI e Provider dependem disto, não de arquivos. */
public interface PackRepository {
    List<StickerPack> list();
    StickerPack get(String id);
    StickerPack create(String name, String publisher, boolean animated) throws IOException;
    void save(StickerPack pack) throws IOException;
    void delete(String id);
    String addSticker(StickerPack pack, byte[] webp) throws IOException;
    void removeSticker(StickerPack pack, String file) throws IOException;
    void setTray(StickerPack pack, byte[] png) throws IOException;
    File file(String packId, String fileName);
}
