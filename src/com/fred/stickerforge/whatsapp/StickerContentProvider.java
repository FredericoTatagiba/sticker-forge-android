package com.fred.stickerforge.whatsapp;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.ServiceLocator;
import com.fred.stickerforge.data.StickerPack;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Collections;
import java.util.List;

/** Contrato exigido pelo WhatsApp (mesmo do app oficial de exemplo da Meta). */
public final class StickerContentProvider extends ContentProvider {
    public static final String AUTHORITY = "com.fred.stickerforge.stickercontentprovider";
    private static final int METADATA = 1, METADATA_SINGLE = 2, STICKERS = 3, ASSET = 4;
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        MATCHER.addURI(AUTHORITY, "metadata", METADATA);
        MATCHER.addURI(AUTHORITY, "metadata/*", METADATA_SINGLE);
        MATCHER.addURI(AUTHORITY, "stickers/*", STICKERS);
        MATCHER.addURI(AUTHORITY, "stickers_asset/*/*", ASSET);
    }
    private static final String[] PACK_COLS = {
        "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher", "sticker_pack_icon",
        "android_play_store_link", "ios_app_download_link", "sticker_pack_publisher_email",
        "sticker_pack_publisher_website", "sticker_pack_privacy_policy_website",
        "sticker_pack_license_agreement_website", "image_data_version",
        "whatsapp_will_not_cache_stickers", "animated_sticker_pack"
    };
    private static final String[] STICKER_COLS = { "sticker_file_name", "sticker_emoji", "sticker_accessibility_text" };
    private static final String DEFAULT_EMOJI = "😀";

    private PackRepository repo;

    @Override public boolean onCreate() {
        repo = ServiceLocator.repository(getContext());
        return true;
    }

    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) {
        switch (MATCHER.match(uri)) {
            case METADATA: return packs(repo.list());
            case METADATA_SINGLE: {
                StickerPack pk = repo.get(uri.getLastPathSegment());
                return packs(pk == null ? Collections.<StickerPack>emptyList() : Collections.singletonList(pk));
            }
            case STICKERS: {
                MatrixCursor c = new MatrixCursor(STICKER_COLS);
                StickerPack pk = repo.get(uri.getLastPathSegment());
                if (pk != null) for (String f : pk.stickers) c.addRow(new Object[]{ f, DEFAULT_EMOJI, "" });
                return c;
            }
            default: throw new IllegalArgumentException("URI desconhecida: " + uri);
        }
    }

    private MatrixCursor packs(List<StickerPack> list) {
        MatrixCursor c = new MatrixCursor(PACK_COLS);
        for (StickerPack pk : list) {
            c.addRow(new Object[]{ pk.id, pk.name, pk.publisher, StickerPack.TRAY,
                "", "", "", "", "", "", String.valueOf(pk.version), 0, pk.animated ? 1 : 0 });
        }
        return c;
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode) throws FileNotFoundException {
        if (MATCHER.match(uri) != ASSET) throw new FileNotFoundException(uri.toString());
        List<String> seg = uri.getPathSegments();
        File f;
        try { f = repo.file(seg.get(1), seg.get(2)); }
        catch (IllegalArgumentException e) { throw new FileNotFoundException(e.getMessage()); }
        if (!f.exists()) throw new FileNotFoundException(f.getName());
        return new AssetFileDescriptor(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY), 0, f.length());
    }

    @Override public String getType(Uri uri) {
        switch (MATCHER.match(uri)) {
            case METADATA: return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".metadata";
            case METADATA_SINGLE: return "vnd.android.cursor.item/vnd." + AUTHORITY + ".metadata";
            case STICKERS: return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".stickers";
            case ASSET: return uri.getLastPathSegment().endsWith(".png") ? "image/png" : "image/webp";
            default: throw new IllegalArgumentException("URI desconhecida: " + uri);
        }
    }

    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
