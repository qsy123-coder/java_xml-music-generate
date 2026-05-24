package com.example.wenxin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.text.SimpleDateFormat;

public final class SongHistoryLogic {

    private SongHistoryLogic() {
    }

    public static List<Song> sortNewestFirst(List<Song> songs) {
        List<Song> sorted = new ArrayList<>();
        if (songs != null) {
            sorted.addAll(songs);
        }
        sorted.sort(Comparator.comparingLong(Song::getGeneratedAt).reversed());
        return sorted;
    }

    public static List<Song> mergeSong(List<Song> songs, Song song) {
        Map<String, Song> merged = new LinkedHashMap<>();
        if (songs != null) {
            for (Song existing : songs) {
                if (existing != null && existing.getId() != null) {
                    merged.put(existing.getId(), existing);
                }
            }
        }
        if (song != null && song.getId() != null) {
            merged.put(song.getId(), song);
        }
        return sortNewestFirst(new ArrayList<>(merged.values()));
    }

    public static List<Song> removeSongById(List<Song> songs, String id) {
        List<Song> kept = new ArrayList<>();
        if (songs == null || id == null || id.trim().isEmpty()) {
            return kept;
        }
        for (Song song : songs) {
            if (song != null && !id.equals(song.getId())) {
                kept.add(song);
            }
        }
        return sortNewestFirst(kept);
    }

    public static boolean hasPlayableAudio(Song song) {
        return song != null && song.getAudioUrl() != null && !song.getAudioUrl().trim().isEmpty();
    }

    public static String formatGeneratedAt(long generatedAt) {
        if (generatedAt <= 0L) {
            return "未知时间";
        }
        return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(generatedAt));
    }
}
