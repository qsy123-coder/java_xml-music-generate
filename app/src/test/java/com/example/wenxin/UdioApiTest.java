package com.example.wenxin;

import com.google.gson.Gson;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class UdioApiTest {

    @Test
    public void generateRequest_usesSonautoV3Fields() {
        SonautoGenerateRequest request = new SonautoGenerateRequest("七天爱情故事中文流行情歌", "完整歌词", "流行", 180);

        assertEquals("七天爱情故事中文流行情歌", request.prompt);
        assertEquals("完整歌词", request.lyrics);
        assertEquals(1, request.num_songs);
        assertEquals(180, request.duration);
        assertEquals(false, request.instrumental);
        assertEquals("mp3", request.output_format);
        assertTrue(request.align_lyrics);
    }

    @Test
    public void generateResponse_readsTaskIdFromSonautoTaskId() {
        SonautoGenerateResponse response = new Gson().fromJson("{\"task_id\":\"task-1\"}", SonautoGenerateResponse.class);
        assertEquals("task-1", response.taskId());
    }

    @Test
    public void generateResponse_readsTaskIdFromGenerationIdFallback() {
        SonautoGenerateResponse response = new Gson().fromJson("{\"generation_id\":\"generation-1\"}", SonautoGenerateResponse.class);
        assertEquals("generation-1", response.taskId());
    }

    @Test
    public void statusResponse_readsSongPathsAudioUrl() {
        SonautoStatusResponse response = new Gson().fromJson("{\"task_id\":\"task-1\",\"status\":\"SUCCESS\",\"song_paths\":[\"https://cdn.sonauto.ai/audio/a.mp3\"]}", SonautoStatusResponse.class);
        assertTrue(response.isCompleted());
        assertEquals("task-1", response.taskId());
        assertEquals("https://cdn.sonauto.ai/audio/a.mp3", response.audioUrl());
    }

    @Test
    public void statusResponse_readsNestedDataAudioUrlFallback() {
        SonautoStatusResponse response = new Gson().fromJson("{\"status\":\"SUCCESS\",\"data\":{\"generation_id\":\"task-2\",\"audio_url\":\"https://cdn.sonauto.ai/audio/b.mp3\",\"cover_url\":\"https://cdn.sonauto.ai/cover/b.jpg\",\"duration\":185,\"lyrics\":\"歌词\"}}", SonautoStatusResponse.class);
        assertEquals("task-2", response.taskId());
        assertEquals("https://cdn.sonauto.ai/audio/b.mp3", response.audioUrl());
        assertEquals("https://cdn.sonauto.ai/cover/b.jpg", response.coverUrl());
        assertEquals(185, response.duration());
        assertEquals("歌词", response.lyrics());
    }

    @Test
    public void statusResponse_prefersAlignedLyricsFromMusicApi() {
        SonautoStatusResponse response = new Gson().fromJson("{\"lyrics\":\"普通歌词\",\"aligned_lyrics\":\"[00:01.00]对齐歌词\"}", SonautoStatusResponse.class);
        assertEquals("[00:01.00]对齐歌词", response.lyrics());
    }

    @Test
    public void sonautoStatus_parsesPlainStringStatus() throws Exception {
        okhttp3.ResponseBody body = okhttp3.ResponseBody.create("\"SUCCESS\"", okhttp3.MediaType.get("application/json"));
        SonautoGenerationStatus status = SonautoGenerationStatus.fromBody(body);
        assertEquals("SUCCESS", status.status);
        assertTrue(status.isCompleted());
    }

    @Test
    public void sonautoStatus_parsesAlignmentStatusObject() throws Exception {
        okhttp3.ResponseBody body = okhttp3.ResponseBody.create("{\"status\":\"SUCCESS\",\"alignment_status\":\"ALIGNING\"}", okhttp3.MediaType.get("application/json"));
        SonautoGenerationStatus status = SonautoGenerationStatus.fromBody(body);
        assertEquals("SUCCESS", status.status);
        assertEquals("ALIGNING", status.alignment_status);
        assertTrue(status.isCompleted());
    }
}
