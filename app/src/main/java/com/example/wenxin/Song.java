package com.example.wenxin;

import com.google.gson.Gson;

import java.io.Serializable;

public class Song implements Serializable {

    public static final String EXTRA_SONG_JSON = "extra_song_json";
    private static final long serialVersionUID = 1L;
    private static final Gson GSON = new Gson();

    private final String id;
    private final String title;
    private final String audioUrl;
    private final String lyrics;
    private final String alignedLyrics;
    private final String coverUrl;
    private final int duration;
    private final String style;
    private final String description;
    private final long generatedAt;

    public Song(String id, String title, String audioUrl, String lyrics, String coverUrl, int duration, String style, String description) {
        this(id, title, audioUrl, lyrics, "", coverUrl, duration, style, description, System.currentTimeMillis());
    }

    public Song(String id, String title, String audioUrl, String lyrics, String coverUrl, int duration, String style, String description, long generatedAt) {
        this(id, title, audioUrl, lyrics, "", coverUrl, duration, style, description, generatedAt);
    }

    public Song(String id, String title, String audioUrl, String lyrics, String alignedLyrics, String coverUrl, int duration, String style, String description) {
        this(id, title, audioUrl, lyrics, alignedLyrics, coverUrl, duration, style, description, System.currentTimeMillis());
    }

    public Song(String id, String title, String audioUrl, String lyrics, String alignedLyrics, String coverUrl, int duration, String style, String description, long generatedAt) {
        this.id = id;
        this.title = title;
        this.audioUrl = audioUrl;
        this.lyrics = lyrics;
        this.alignedLyrics = alignedLyrics;
        this.coverUrl = coverUrl;
        this.duration = duration;
        this.style = style;
        this.description = description;
        this.generatedAt = generatedAt;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public String getLyrics() {
        return lyrics;
    }

    public String getAlignedLyrics() {
        return alignedLyrics;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public int getDuration() {
        return duration;
    }

    public String getStyle() {
        return style;
    }

    public String getDescription() {
        return description;
    }

    public long getGeneratedAt() {
        return generatedAt;
    }

    public String getArtistOrStyle() {
        return style == null || style.trim().isEmpty() ? "AI 生成" : style.trim();
    }

    public Song withGeneratedAt(long value) {
        return new Song(id, title, audioUrl, lyrics, alignedLyrics, coverUrl, duration, style, description, value);
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static Song fromJson(String json) {
        return GSON.fromJson(json, Song.class);
    }
}
