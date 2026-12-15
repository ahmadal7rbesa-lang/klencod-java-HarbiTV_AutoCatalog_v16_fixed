package com.harbitv.app;

public final class MediaItem {
    public final String id;
    public final String title;
    public final String category;
    public final String arabicMode;
    public final String releaseDate;
    public final long timestamp;
    public final String meta;

    public MediaItem(String id, String title, String category, String arabicMode,
                     String releaseDate, long timestamp, String meta) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.arabicMode = arabicMode;
        this.releaseDate = releaseDate;
        this.timestamp = timestamp;
        this.meta = meta;
    }
}
