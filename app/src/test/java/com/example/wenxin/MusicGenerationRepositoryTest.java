package com.example.wenxin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MusicGenerationRepositoryTest {

    @Test
    public void buildLyricsPrompt_forbidsNonSingableInstructions() {
        String prompt = MusicGenerationLogic.buildLyricsPrompt("七天爱情故事", "流行");

        assertTrue(prompt.contains("七天爱情故事"));
        assertTrue(prompt.contains("流行"));
        assertTrue(prompt.contains("至少 24 行"));
        assertTrue(prompt.contains("只输出歌名和可演唱歌词"));
        assertTrue(prompt.contains("不要输出任何编曲建议"));
        assertTrue(prompt.contains("不要写乐器、伴奏、音色、鼓点"));
        assertFalse(prompt.contains("输出必须严格包含以下结构"));
    }

    @Test
    public void sonautoStatusResponse_convertsAlignedArrayToTimedLyrics() {
        String json = "{\"aligned_lyrics\":["
                + "{\"text\":\"第一句\",\"start_time\":1.25},"
                + "{\"text\":\"第二句\",\"start_time\":5.5}]}";

        SonautoStatusResponse response = new com.google.gson.Gson().fromJson(json, SonautoStatusResponse.class);

        assertEquals("[00:01.25]第一句\n[00:05.50]第二句", response.lyrics());
    }

    @Test
    public void sonautoStatusResponse_groupsWordTokensIntoShortLines() {
        String json = "{\"aligned_lyrics\":["
                + "{\"word\":\"我\",\"start_time\":1.0},"
                + "{\"word\":\"们\",\"start_time\":1.4},"
                + "{\"word\":\"出\",\"start_time\":1.8},"
                + "{\"word\":\"发\",\"start_time\":2.2}]}";

        SonautoStatusResponse response = new com.google.gson.Gson().fromJson(json, SonautoStatusResponse.class);

        assertEquals(1, response.lyrics().split("\\n").length);
    }

    @Test
    public void sonautoStatusResponse_prefersCompleteAlignedLyricsOverSparseLyrics() {
        String json = "{\"lyrics\":\"第一句\\n第二句\\n第三句\\n第四句\",\"aligned_lyrics\":["
                + "{\"text\":\"第一句\",\"start_time\":1.25},"
                + "{\"text\":\"第二句\",\"start_time\":5.5}]}";

        SonautoStatusResponse response = new com.google.gson.Gson().fromJson(json, SonautoStatusResponse.class);

        assertEquals("[00:01.25]第一句\n[00:05.50]第二句", response.lyrics());
    }

    @Test
    public void sonautoStatusResponse_readsCoverFromAlternateFields() {
        String json = "{\"cover_image_url\":\"https://cdn.sonauto.ai/cover.jpg\",\"song_paths\":[\"https://cdn.sonauto.ai/audio.mp3\"]}";

        SonautoStatusResponse response = new com.google.gson.Gson().fromJson(json, SonautoStatusResponse.class);

        assertEquals("https://cdn.sonauto.ai/cover.jpg", response.coverUrl());
        assertEquals("https://cdn.sonauto.ai/audio.mp3", response.audioUrl());
    }

    @Test
    public void sonautoStatusData_readsCoverFromAlternateFields() {
        String json = "{\"data\":{\"cover_image_url\":\"https://cdn.sonauto.ai/cover2.jpg\",\"song_paths\":[\"https://cdn.sonauto.ai/audio2.mp3\"]}}";

        SonautoStatusResponse response = new com.google.gson.Gson().fromJson(json, SonautoStatusResponse.class);

        assertEquals("https://cdn.sonauto.ai/cover2.jpg", response.coverUrl());
        assertEquals("https://cdn.sonauto.ai/audio2.mp3", response.audioUrl());
    }

    @Test
    public void songJsonRoundTrip_keepsSongFields() {
        Song song = new Song(
                "song-1",
                "七天爱情故事",
                "https://example.com/audio.mp3",
                "主歌内容",
                "https://example.com/cover.jpg",
                180,
                "流行",
                "七天爱情故事，周杰伦风格"
        );

        Song restored = Song.fromJson(song.toJson());

        assertNotNull(restored);
        assertEquals(song.getId(), restored.getId());
        assertEquals(song.getTitle(), restored.getTitle());
        assertEquals(song.getAudioUrl(), restored.getAudioUrl());
        assertEquals(song.getLyrics(), restored.getLyrics());
        assertEquals(song.getAlignedLyrics(), restored.getAlignedLyrics());
        assertEquals(song.getCoverUrl(), restored.getCoverUrl());
        assertEquals(song.getDuration(), restored.getDuration());
        assertEquals(song.getStyle(), restored.getStyle());
        assertEquals(song.getDescription(), restored.getDescription());
    }

    @Test
    public void mockRepository_returnsCompleteSong() throws Exception {
        MusicGenerationRepository repository = MusicGenerationRepository.createMock();

        Song song = repository.generateSong("七天爱情故事", "流行");

        assertNotNull(song);
        assertTrue(song.getTitle().contains("七天爱情故事") || song.getLyrics().contains("七天爱情故事"));
        assertTrue(song.getAudioUrl().startsWith("https://"));
        assertTrue(song.getAudioUrl().endsWith(".mp3"));
        assertEquals("流行", song.getStyle());
        assertEquals("七天爱情故事", song.getDescription());
        assertTrue(song.getDuration() > 0);
        assertFalse(song.getLyrics().contains("情绪说明"));
        assertFalse(song.getLyrics().contains("编曲建议"));
        assertTrue(song.getLyrics().split("\\n").length >= 4);
    }
}
