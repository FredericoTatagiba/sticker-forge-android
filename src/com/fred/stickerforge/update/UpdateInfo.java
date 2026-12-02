package com.fred.stickerforge.update;

public final class UpdateInfo {
    public final String version, apkUrl, notes;
    UpdateInfo(String version, String apkUrl, String notes) {
        this.version = version; this.apkUrl = apkUrl; this.notes = notes;
    }
}
