package com.example.wenxin;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SongHistoryLogicTest {

    @Test
    public void sortNewestFirst_ordersByGeneratedAtDescending() {
        Song oldSong = new Song("1", "旧歌", "https://example.com/1.mp3", "歌词", "", 180, "流行", "旧描述", 1000L);
        Song newSong = new Song("2", "新歌", "https://example.com/2.mp3", "歌词", "", 180, "电子", "新描述", 3000L);
        Song middleSong = new Song("3", "中间", "https://example.com/3.mp3", "歌词", "", 180, "民谣", "中间描述", 2000L);

        List<Song> sorted = SongHistoryLogic.sortNewestFirst(Arrays.asList(oldSong, newSong, middleSong));

        assertEquals("2", sorted.get(0).getId());
        assertEquals("3", sorted.get(1).getId());
        assertEquals("1", sorted.get(2).getId());
    }

    @Test
    public void mergeSong_replacesExistingSongAndKeepsNewestFirst() {
        Song original = new Song("same", "旧标题", "https://example.com/old.mp3", "旧歌词", "", 180, "流行", "描述", 1000L);
        Song updated = new Song("same", "新标题", "https://example.com/new.mp3", "新歌词", "", 180, "流行", "描述", 3000L);

        List<Song> merged = SongHistoryLogic.mergeSong(Arrays.asList(original), updated);

        assertEquals(1, merged.size());
        assertEquals("新标题", merged.get(0).getTitle());
        assertEquals("https://example.com/new.mp3", merged.get(0).getAudioUrl());
    }

    @Test
    public void removeSongById_deletesOnlyTargetSongAndKeepsOrder() {
        Song one = new Song("1", "一", "https://example.com/1.mp3", "歌词", "", 180, "流行", "描述", 1000L);
        Song two = new Song("2", "二", "https://example.com/2.mp3", "歌词", "", 180, "流行", "描述", 3000L);
        Song three = new Song("3", "三", "https://example.com/3.mp3", "歌词", "", 180, "流行", "描述", 2000L);

        List<Song> result = SongHistoryLogic.removeSongById(Arrays.asList(one, two, three), "2");

        assertEquals(2, result.size());
        assertEquals("3", result.get(0).getId());
        assertEquals("1", result.get(1).getId());
    }

    @Test
    public void hasPlayableAudio_checksNonBlankUrl() {
        assertFalse(SongHistoryLogic.hasPlayableAudio(null));
        assertFalse(SongHistoryLogic.hasPlayableAudio(new Song("1", "空", " ", "", "", 0, "", "", 0L)));
        assertTrue(SongHistoryLogic.hasPlayableAudio(new Song("2", "可播", "https://example.com/a.mp3", "", "", 0, "", "", 0L)));
    }
}
