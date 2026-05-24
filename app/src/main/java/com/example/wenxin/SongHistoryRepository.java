package com.example.wenxin;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SongHistoryRepository {

    private static final String PREF_NAME = "song_history_store";
    private static final String KEY_SONGS = "songs_json";
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<Song>>() {
    }.getType();

    private final SharedPreferences preferences;

    public SongHistoryRepository(Context context) {
        this.preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public synchronized void saveSong(Song song) {
        if (song == null || song.getId() == null || song.getId().trim().isEmpty()) {
            return;
        }
        List<Song> songs = getSongs();
        songs = SongHistoryLogic.mergeSong(songs, normalizeSong(song));
        preferences.edit().putString(KEY_SONGS, GSON.toJson(songs, LIST_TYPE)).apply();
    }

    public synchronized List<Song> getSongs() {
        String json = preferences.getString(KEY_SONGS, null);
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        List<Song> songs = GSON.fromJson(json, LIST_TYPE);
        if (songs == null) {
            return new ArrayList<>();
        }
        return SongHistoryLogic.sortNewestFirst(songs);
    }

    public synchronized Song findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        for (Song song : getSongs()) {
            if (id.equals(song.getId())) {
                return song;
            }
        }
        return null;
    }

    public synchronized void deleteSong(String id) {
        if (id == null || id.trim().isEmpty()) {
            return;
        }
        List<Song> kept = SongHistoryLogic.removeSongById(getSongs(), id);
        preferences.edit().putString(KEY_SONGS, GSON.toJson(kept, LIST_TYPE)).apply();
    }

    public synchronized void clear() {
        preferences.edit().remove(KEY_SONGS).apply();
    }

    private Song normalizeSong(Song song) {
        if (song.getGeneratedAt() > 0L) {
            return song;
        }
        return song.withGeneratedAt(System.currentTimeMillis());
    }
}
