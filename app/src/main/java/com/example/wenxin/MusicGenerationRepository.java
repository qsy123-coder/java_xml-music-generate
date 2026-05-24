package com.example.wenxin;

import android.util.Log;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MusicGenerationRepository {

    private static final String TAG = "MusicGenerationRepo";
    private static final int DEFAULT_DURATION_SECONDS = 180;
    private static final int MAX_POLL_COUNT = 100;
    private static final long POLL_INTERVAL_MS = 6000L;

    private final ApiService lyricsApiService;
    private final ApiService musicApiService;
    private final String llmApiKey;
    private final String musicApiKey;
    private final boolean mockMusic;

    private MusicGenerationRepository(ApiService lyricsApiService, ApiService musicApiService, String llmApiKey, String musicApiKey, boolean mockMusic) {
        this.lyricsApiService = lyricsApiService;
        this.musicApiService = musicApiService;
        this.llmApiKey = llmApiKey;
        this.musicApiKey = musicApiKey;
        this.mockMusic = mockMusic;
    }

    public static MusicGenerationRepository createDefault() {
        boolean missingLlmConfig = isBlank(BuildConfig.LLM_BASE_URL) || isBlank(BuildConfig.LLM_API_KEY);
        boolean missingMusicConfig = isBlank(BuildConfig.MUSIC_BASE_URL) || isBlank(BuildConfig.MUSIC_API_KEY);
        boolean useMockMusic = BuildConfig.USE_MOCK_MUSIC_GENERATION || missingMusicConfig;
        ApiService lyricsService = missingLlmConfig ? null : createRetrofitService(BuildConfig.LLM_BASE_URL);
        ApiService musicService = useMockMusic ? null : createRetrofitService(ensureSonautoV1BaseUrl(BuildConfig.MUSIC_BASE_URL));
        return new MusicGenerationRepository(lyricsService, musicService, BuildConfig.LLM_API_KEY, BuildConfig.MUSIC_API_KEY, useMockMusic);
    }

    public static MusicGenerationRepository createMock() {
        return new MusicGenerationRepository(null, null, "", "", true);
    }

    public Song generateSong(String description, String style) throws IOException, InterruptedException {
        if (!MusicGenerationLogic.isValidDescription(description)) {
            throw new IllegalArgumentException("请至少输入 4 个字的歌曲描述");
        }
        String lyricsPrompt = MusicGenerationLogic.buildLyricsPrompt(description, style);
        String lyrics;
        String title;
        if (lyricsApiService == null) {
            lyrics = MusicGenerationLogic.generateMockLyrics(description, style);
            title = MusicGenerationLogic.extractTitle(lyrics, description);
        } else {
            ChatCompletionResponse lyricsResponse = generateLyrics(lyricsPrompt);
            String rawLyrics = lyricsResponse.firstContent();
            title = MusicGenerationLogic.extractTitle(rawLyrics, description);
            lyrics = MusicGenerationLogic.cleanPlayableLyrics(rawLyrics);
            if (lyrics.trim().isEmpty()) {
                String mockLyrics = MusicGenerationLogic.generateMockLyrics(description, style);
                title = MusicGenerationLogic.extractTitle(mockLyrics, description);
                lyrics = MusicGenerationLogic.cleanPlayableLyrics(mockLyrics);
            }
        }
        if (mockMusic) {
            return generateMockSong(description, style, lyrics, title);
        }
        try {
            SonautoGenerateResponse task = createMusicTask(description, lyrics, style, title);
            SonautoStatusResponse result = pollMusicResult(task.taskId());
            String originalLyrics = MusicGenerationLogic.cleanPlayableLyrics(lyrics);
            String alignedLyrics = alignLyricsWithAudio(result.audioUrl(), originalLyrics, result);
            String selectedLyrics = chooseBestLyrics(originalLyrics, alignedLyrics);
            return new Song(
                    firstNotBlank(result.taskId(), task.taskId(), UUID.randomUUID().toString()),
                    firstNotBlank(result.title(), title),
                    result.audioUrl(),
                    selectedLyrics,
                    alignedLyrics,
                    result.coverUrl(),
                    result.duration() > 0 ? result.duration() : DEFAULT_DURATION_SECONDS,
                    style,
                    description.trim()
            );
        } catch (IOException exception) {
            if (ApiDiagnostics.isTlsHandshakeClosed(exception)) {
                Log.w(TAG, "Sonauto TLS handshake closed, fallback to mock music.", exception);
                return generateMockSong(description, style, lyrics, title);
            }
            throw exception;
        }
    }

    private ChatCompletionResponse generateLyrics(String prompt) throws IOException {
        Response<ChatCompletionResponse> response;
        try {
            response = lyricsApiService.generateLyrics(bearer(llmApiKey), new ChatCompletionRequest("deepseek-ai/DeepSeek-V3", prompt, 0.7, 1600)).execute();
        } catch (IOException exception) {
            throw new IOException(ApiDiagnostics.networkFailure("歌词生成", exception), exception);
        }
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException(ApiDiagnostics.responseFailure("歌词生成", response));
        }
        return response.body();
    }

    private SonautoGenerateResponse createMusicTask(String description, String lyrics, String style, String title) throws IOException {
        SonautoGenerateRequest request = new SonautoGenerateRequest(buildMusicPrompt(description, style, title), lyrics, style, DEFAULT_DURATION_SECONDS);
        Response<SonautoGenerateResponse> response;
        try {
            Log.d(TAG, "createMusicTask provider=Sonauto, title=" + title + ", style=" + style);
            response = musicApiService.createMusicTask(bearer(musicApiKey), request).execute();
        } catch (IOException exception) {
            throw new IOException(ApiDiagnostics.networkFailure("音乐生成任务创建", exception), exception);
        }
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException(ApiDiagnostics.responseFailure("音乐生成任务创建", response));
        }
        String taskId = response.body().taskId();
        Log.d(TAG, "createMusicTask provider=Sonauto, taskId=" + taskId + ", message=" + response.body().message);
        if (isBlank(taskId)) {
            throw new IOException("音乐生成任务创建成功但未返回 task_id/generation_id，message=" + response.body().message);
        }
        return response.body();
    }

    private SonautoStatusResponse pollMusicResult(String taskId) throws IOException, InterruptedException {
        if (isBlank(taskId)) {
            throw new IOException("音乐生成任务 ID 为空");
        }
        String lastStatus = "UNKNOWN";
        for (int i = 0; i < MAX_POLL_COUNT; i++) {
            Response<ResponseBody> response;
            try {
                response = musicApiService.getMusicTaskStatus(bearer(musicApiKey), taskId, true).execute();
            } catch (IOException exception) {
                throw new IOException(ApiDiagnostics.networkFailure("音乐生成状态查询", exception), exception);
            }
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException(ApiDiagnostics.responseFailure("音乐生成状态查询", response));
            }
            SonautoGenerationStatus status = SonautoGenerationStatus.fromBody(response.body());
            lastStatus = status.status == null ? "UNKNOWN" : status.status;
            Log.d(TAG, "pollMusicResult attempt=" + (i + 1) + ", taskId=" + taskId + ", status=" + status.status + ", alignment=" + status.alignment_status);
            if (status.isCompleted()) {
                if (status.isAlignmentInProgress()) {
                    Thread.sleep(POLL_INTERVAL_MS);
                    continue;
                }
                SonautoStatusResponse result = fetchMusicDetail(taskId);
                if (hasIncompleteAlignedLyrics(result)) {
                    Thread.sleep(POLL_INTERVAL_MS);
                    continue;
                }
                return result;
            }
            if (status.isFailed()) {
                throw new IOException("音乐生成失败，taskId=" + taskId + "，状态=" + lastStatus);
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }
        throw new IOException("音乐生成仍在处理中，taskId=" + taskId + "，最后状态=" + lastStatus + "，请稍后重试或继续查询");
    }

    private boolean hasIncompleteAlignedLyrics(SonautoStatusResponse result) {
        if (result == null) {
            return true;
        }
        if (result.alignment_status != null && ("REQUESTED".equalsIgnoreCase(result.alignment_status)
                || "TASK_SENT".equalsIgnoreCase(result.alignment_status)
                || "ALIGNING".equalsIgnoreCase(result.alignment_status))) {
            return true;
        }
        return false;
    }

    private String alignLyricsWithAudio(String audioUrl, String originalLyrics, SonautoStatusResponse result) throws IOException {
        String existingAligned = MusicGenerationLogic.cleanPlayableLyrics(result == null ? null : result.lyrics());
        if (!isBlank(existingAligned) && countLyricLines(existingAligned) >= Math.max(2, countLyricLines(originalLyrics) / 2)) {
            return existingAligned;
        }
        if (isBlank(audioUrl) || isBlank(originalLyrics) || musicApiService == null) {
            return existingAligned;
        }
        java.io.File tempAudioFile = null;
        try {
            tempAudioFile = downloadAudioToTempFile(audioUrl);
            if (tempAudioFile == null || !tempAudioFile.exists()) {
                return existingAligned;
            }
            Response<SonautoStatusResponse> response = musicApiService.alignLyrics(
                    bearer(musicApiKey),
                    okhttp3.MultipartBody.Part.createFormData("audio_file", tempAudioFile.getName(), okhttp3.RequestBody.create(tempAudioFile, okhttp3.MediaType.parse("audio/mpeg"))),
                    okhttp3.RequestBody.create(originalLyrics, okhttp3.MediaType.parse("text/plain; charset=utf-8"))
            ).execute();
            if (response.isSuccessful() && response.body() != null) {
                String aligned = MusicGenerationLogic.cleanPlayableLyrics(response.body().lyrics());
                if (!isBlank(aligned)) {
                    return aligned;
                }
            }
        } catch (IOException exception) {
            throw new IOException(ApiDiagnostics.networkFailure("歌词二次对齐", exception), exception);
        } finally {
            if (tempAudioFile != null && tempAudioFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tempAudioFile.delete();
            }
        }
        return existingAligned;
    }

    private java.io.File downloadAudioToTempFile(String audioUrl) throws IOException {
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
        okhttp3.Request request = new okhttp3.Request.Builder().url(audioUrl).get().build();
        okhttp3.Response response = client.newCall(request).execute();
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("下载音频失败，status=" + response.code());
        }
        java.io.File tempFile = java.io.File.createTempFile("sonauto_audio_", ".mp3");
        try (java.io.InputStream inputStream = response.body().byteStream(); java.io.FileOutputStream outputStream = new java.io.FileOutputStream(tempFile)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, read);
            }
            outputStream.flush();
        }
        return tempFile;
    }

    private String chooseBestLyrics(String originalLyrics, String alignedLyrics) {
        String original = MusicGenerationLogic.cleanPlayableLyrics(originalLyrics);
        String apiLyrics = MusicGenerationLogic.cleanPlayableLyrics(alignedLyrics);
        if (isBlank(apiLyrics)) {
            return original;
        }
        if (isBlank(original)) {
            return apiLyrics;
        }
        int originalLineCount = countLyricLines(original);
        int apiLineCount = countLyricLines(apiLyrics);
        if (apiLineCount < Math.max(2, originalLineCount / 2)) {
            Log.w(TAG, "Sonauto aligned lyrics look incomplete, using original lyrics. originalLines=" + originalLineCount + ", apiLines=" + apiLineCount);
            return original;
        }
        return apiLyrics;
    }

    private static int countLyricLines(String lyrics) {
        if (isBlank(lyrics)) {
            return 0;
        }
        int count = 0;
        String[] lines = lyrics.replace("\r", "").split("\n");
        for (String line : lines) {
            if (line != null && !line.trim().isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private SonautoStatusResponse fetchMusicDetail(String taskId) throws IOException {
        try {
            Response<SonautoStatusResponse> response = musicApiService.getMusicTaskResult(bearer(musicApiKey), taskId).execute();
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException(ApiDiagnostics.responseFailure("音乐生成详情查询", response));
            }
            SonautoStatusResponse result = response.body();
            Log.d(TAG, "fetchMusicDetail taskId=" + taskId + ", status=" + result.status + ", audioUrl=" + result.audioUrl());
            return result;
        } catch (IOException exception) {
            throw new IOException(ApiDiagnostics.networkFailure("音乐生成详情查询", exception), exception);
        }
    }

    private String buildMusicPrompt(String description, String style, String title) {
        String safeStyle = isBlank(style) ? "流行" : style.trim();
        String safeTitle = isBlank(title) ? "中文歌曲" : title.trim();
        return "一首名为《" + safeTitle + "》的中文" + safeStyle
                + "歌曲，主题是：" + description.trim()
                + "。旋律抓耳，情绪有层次，适合移动端音乐播放器播放。";
    }

    private Song generateMockSong(String description, String style, String lyrics, String title) {
        String id = "mock-" + Math.abs((description + style).hashCode());
        return new Song(id, title, "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3", MusicGenerationLogic.cleanPlayableLyrics(lyrics), "", DEFAULT_DURATION_SECONDS, style == null || style.trim().isEmpty() ? "流行" : style.trim(), description.trim());
    }

    private static ApiService createRetrofitService(String baseUrl) {
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BASIC);
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(90, TimeUnit.SECONDS)
                .callTimeout(120, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder().header("Accept", "application/json").header("User-Agent", "WenXin-Android/1.0 OkHttp").build()))
                .addInterceptor(loggingInterceptor)
                .build();
        return new Retrofit.Builder().baseUrl(ensureTrailingSlash(baseUrl)).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(ApiService.class);
    }

    private static String bearer(String apiKey) {
        return "Bearer " + apiKey;
    }

    private static String ensureTrailingSlash(String value) {
        return value.endsWith("/") ? value : value + "/";
    }

    private static String ensureSonautoV1BaseUrl(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.endsWith("/v1")) {
            return trimmed + "/";
        }
        if (trimmed.endsWith("/v1/")) {
            return trimmed;
        }
        return (trimmed.endsWith("/") ? trimmed : trimmed + "/") + "v1/";
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String firstNotBlank(String first, String fallback) {
        return isBlank(first) ? fallback : first;
    }

    private static String firstNotBlank(String first, String second, String third) {
        return firstNotBlank(firstNotBlank(first, second), third);
    }
}
