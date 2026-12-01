package com.fred.stickerforge.ui;

import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.StickerPack;
import java.util.ArrayList;
import java.util.List;

final class StickerGridAdapter extends BaseAdapter {
    private final PackRepository repo;
    private final String packId;
    private List<String> files = new ArrayList<String>();

    StickerGridAdapter(PackRepository repo, StickerPack pack) { this.repo = repo; this.packId = pack.id; }

    /** Snapshot: a importação altera a lista em outra thread. */
    void setPack(StickerPack p) { files = new ArrayList<String>(p.stickers); notifyDataSetChanged(); }

    @Override public int getCount() { return files.size(); }
    @Override public String getItem(int i) { return files.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override public View getView(int i, View v, ViewGroup parent) {
        ImageView iv = (ImageView) v;
        if (iv == null) {
            iv = new ImageView(parent.getContext());
            int size = (int) (96 * parent.getResources().getDisplayMetrics().density);
            iv.setLayoutParams(new AbsListView.LayoutParams(AbsListView.LayoutParams.MATCH_PARENT, size));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setBackgroundColor(0xFFEDE7F6);
        }
        iv.setImageBitmap(Thumbnails.load(repo.file(packId, getItem(i))));
        return iv;
    }
}
