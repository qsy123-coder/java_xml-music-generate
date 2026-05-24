package com.example.wenxin;

import android.content.Context;
import android.content.SharedPreferences;

public class NowPlayingSongStore {

    private static final String PREF_NAME = "now_playing_song_store";
    private static final String KEY_SONG_JSON = "song_json";

    private final SharedPreferences preferences;

    public NowPlayingSongStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void save(Song song) {
        if (song == null) {
            preferences.edit().remove(KEY_SONG_JSON).apply();
            return;
        }
        preferences.edit().putString(KEY_SONG_JSON, song.toJson()).apply();
    }

    public Song get() {
        String json = preferences.getString(KEY_SONG_JSON, null);
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            return Song.fromJson(json);
        } catch (Exception exception) {
            return null;
        }
    }

    public void clear() {
        preferences.edit().remove(KEY_SONG_JSON).apply();
    }
}
