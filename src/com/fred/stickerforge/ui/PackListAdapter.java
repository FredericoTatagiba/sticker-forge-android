package com.fred.stickerforge.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import com.fred.stickerforge.R;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.StickerPack;
import java.util.ArrayList;
import java.util.List;

final class PackListAdapter extends BaseAdapter {
    private final PackRepository repo;
    private List<StickerPack> items = new ArrayList<StickerPack>();

    PackListAdapter(PackRepository repo) { this.repo = repo; }

    void setItems(List<StickerPack> list) { items = list; notifyDataSetChanged(); }

    @Override public int getCount() { return items.size(); }
    @Override public StickerPack getItem(int i) { return items.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override public View getView(int i, View v, ViewGroup parent) {
        if (v == null) v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_pack, parent, false);
        StickerPack p = getItem(i);
        ((TextView) v.findViewById(R.id.name)).setText(p.name);
        ((TextView) v.findViewById(R.id.info)).setText(p.publisher + " • " + p.stickers.size() + " figurinhas" + (p.animated ? " • animado" : ""));
        ((ImageView) v.findViewById(R.id.tray)).setImageBitmap(Thumbnails.load(repo.file(p.id, StickerPack.TRAY)));
        return v;
    }
}
