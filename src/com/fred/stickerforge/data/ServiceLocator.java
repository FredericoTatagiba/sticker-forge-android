package com.fred.stickerforge.data;

import android.content.Context;

/** Composition root: um único repositório compartilhado por UI e Provider. */
public final class ServiceLocator {
    private static PackRepository repo;
    private ServiceLocator() {}

    public static synchronized PackRepository repository(Context ctx) {
        if (repo == null) repo = new FilePackRepository(ctx.getApplicationContext());
        return repo;
    }
}
