package com.example.wenxin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("chat/completions")
    Call<ChatCompletionResponse> generateLyrics(@Header("Authorization") String authorization, @Body ChatCompletionRequest request);

    @POST("generations/v3")
    Call<SonautoGenerateResponse> createMusicTask(@Header("Authorization") String authorization, @Body SonautoGenerateRequest request);

    @GET("generations/status/{generationId}")
    Call<ResponseBody> getMusicTaskStatus(@Header("Authorization") String authorization, @Path("generationId") String generationId, @Query("include_alignment") boolean includeAlignment);

    @GET("generations/{generationId}")
    Call<SonautoStatusResponse> getMusicTaskResult(@Header("Authorization") String authorization, @Path("generationId") String generationId);

    @Multipart
    @POST("lyrics/align")
    Call<SonautoStatusResponse> alignLyrics(@Header("Authorization") String authorization, @Part MultipartBody.Part audioFile, @Part("lyrics") RequestBody lyrics);
}

class SonautoLyricsAlignResponse {
    Object aligned_lyrics;
    Object alignedLyrics;

    String lyrics() {
        String value = normalizeAlignedLyrics(aligned_lyrics);
        if (!isBlank(value)) {
            return value;
        }
        return normalizeAlignedLyrics(alignedLyrics);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String normalizeAlignedLyrics(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return ((String) value).trim();
        }
        if (value instanceof List) {
            StringBuilder builder = new StringBuilder();
            for (Object item : (List<?>) value) {
                if (item == null) {
                    continue;
                }
                String line = item.toString().trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(line);
            }
            return builder.length() == 0 ? null : builder.toString();
        }
        return value.toString();
    }
}

class ChatCompletionRequest {
    final String model;
    final List<ChatMessageRequest> messages;
    final double temperature;
    final int max_tokens;

    ChatCompletionRequest(String model, String prompt, double temperature, int maxTokens) {
        this.model = model;
        this.messages = Collections.singletonList(new ChatMessageRequest("user", prompt));
        this.temperature = temperature;
        this.max_tokens = maxTokens;
    }
}

class ChatMessageRequest {
    final String role;
    final String content;

    ChatMessageRequest(String role, String content) {
        this.role = role;
        this.content = content;
    }
}

class ChatCompletionResponse {
    List<ChatChoice> choices;

    String firstContent() {
        if (choices == null || choices.isEmpty() || choices.get(0) == null || choices.get(0).message == null) {
            return "";
        }
        return choices.get(0).message.content == null ? "" : choices.get(0).message.content;
    }
}

class ChatChoice {
    ChatMessageResponse message;
}

class ChatMessageResponse {
    String role;
    String content;
}

class SonautoGenerateRequest {
    final String prompt;
    final String lyrics;
    final int num_songs;
    final int duration;
    final boolean instrumental;
    final String output_format;
    final boolean align_lyrics;

    SonautoGenerateRequest(String prompt, String lyrics, String style, int durationSeconds) {
        this.prompt = prompt;
        this.lyrics = lyrics;
        this.num_songs = 1;
        this.duration = durationSeconds;
        this.instrumental = false;
        this.output_format = "mp3";
        this.align_lyrics = true;
    }
}

class SonautoGenerateResponse {
    String task_id;
    String generation_id;
    String id;
    String message;

    String taskId() {
        return firstNotBlank(firstNotBlank(task_id, generation_id), id);
    }

    private static String firstNotBlank(String first, String second) {
        return first != null && !first.trim().isEmpty() ? first : second == null || second.trim().isEmpty() ? null : second;
    }
}

class SonautoGenerationStatus {
    String status;
    String alignment_status;

    static SonautoGenerationStatus fromBody(ResponseBody body) throws IOException {
        SonautoGenerationStatus parsed = new SonautoGenerationStatus();
        String text = body == null ? "" : body.string();
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            JsonObject object = JsonParser.parseString(trimmed).getAsJsonObject();
            parsed.status = getString(object, "status");
            parsed.alignment_status = getString(object, "alignment_status");
        } else {
            parsed.status = trimmed.replace("\"", "");
        }
        return parsed;
    }

    boolean isCompleted() {
        return "SUCCESS".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status) || "completed".equalsIgnoreCase(status);
    }

    boolean isFailed() {
        return "FAILURE".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status) || "ERROR".equalsIgnoreCase(status) || "failed".equalsIgnoreCase(status);
    }

    boolean isAlignmentInProgress() {
        return "REQUESTED".equalsIgnoreCase(alignment_status)
                || "TASK_SENT".equalsIgnoreCase(alignment_status)
                || "ALIGNING".equalsIgnoreCase(alignment_status);
    }

    private static String getString(JsonObject object, String key) {
        return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : null;
    }
}

class SonautoStatusResponse {
    String task_id;
    String generation_id;
    String id;
    String status;
    String alignment_status;
    String error_message;
    String errorMessage;
    String message;
    String error;
    String audio_url;
    String audioUrl;
    String title;
    Object aligned_lyrics;
    Object alignedLyrics;
    String lyrics;
    String cover_image_url;
    String coverImageUrl;
    String image_url;
    String imageUrl;
    String artwork_url;
    String artworkUrl;
    String thumbnail_url;
    String thumbnailUrl;
    String cover_url;
    String coverUrl;
    int duration;
    List<String> song_paths;
    List<SonautoSong> songs;
    SonautoStatusData data;

    boolean isCompleted() {
        return "SUCCESS".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status) || "completed".equalsIgnoreCase(status) || audioUrl() != null;
    }

    boolean isFailed() {
        return "FAILURE".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status) || "ERROR".equalsIgnoreCase(status) || "failed".equalsIgnoreCase(status);
    }

    String taskId() {
        if (data != null) {
            String nested = firstNotBlank(firstNotBlank(data.task_id, data.generation_id), data.id);
            if (nested != null) {
                return nested;
            }
        }
        return firstNotBlank(firstNotBlank(task_id, generation_id), id);
    }

    String title() {
        return data != null && !isBlank(data.title) ? data.title : title;
    }

    String audioUrl() {
        String direct = firstNotBlank(audio_url, audioUrl);
        if (direct != null) {
            return direct;
        }
        if (song_paths != null && !song_paths.isEmpty()) {
            for (String path : song_paths) {
                if (!isBlank(path) && isAudioUrl(path)) {
                    return path;
                }
            }
            return song_paths.get(0);
        }
        if (songs != null && !songs.isEmpty()) {
            String songUrl = firstNotBlank(songs.get(0).audio_url, songs.get(0).audioUrl);
            if (songUrl != null) {
                return songUrl;
            }
        }
        return data == null ? null : data.audioUrl();
    }

    String coverUrl() {
        String direct = firstNotBlank(firstNotBlank(firstNotBlank(cover_url, coverUrl), firstNotBlank(cover_image_url, coverImageUrl)), firstNotBlank(firstNotBlank(image_url, imageUrl), firstNotBlank(artwork_url, artworkUrl)));
        if (direct != null) {
            return direct;
        }
        if (songs != null && !songs.isEmpty()) {
            String songCover = firstNotBlank(firstNotBlank(firstNotBlank(songs.get(0).cover_url, songs.get(0).coverUrl), firstNotBlank(songs.get(0).cover_image_url, songs.get(0).coverImageUrl)), firstNotBlank(firstNotBlank(songs.get(0).image_url, songs.get(0).imageUrl), firstNotBlank(songs.get(0).artwork_url, songs.get(0).artworkUrl)));
            if (songCover != null) {
                return songCover;
            }
        }
        return data == null ? null : data.coverUrl();
    }

    String lyrics() {
        String aligned = normalizeAlignedLyrics(aligned_lyrics);
        if (!isBlank(aligned)) {
            return aligned;
        }
        if (!isBlank(lyrics)) {
            return lyrics;
        }
        if (songs != null && !songs.isEmpty()) {
            SonautoSong song = songs.get(0);
            String songLyrics = firstNotBlank(normalizeAlignedLyrics(song.aligned_lyrics), normalizeAlignedLyrics(song.alignedLyrics));
            if (!isBlank(songLyrics)) {
                return songLyrics;
            }
            if (!isBlank(song.lyrics)) {
                return song.lyrics;
            }
        }
        return data == null ? null : data.lyrics();
    }

    boolean hasPlayableLyrics() {
        return !isBlank(lyrics());
    }

    private static String normalizeAlignedLyrics(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return ((String) value).trim();
        }
        if (value instanceof List) {
            return listToLyrics((List<?>) value);
        }
        if (value instanceof java.util.Map) {
            return mapToLyrics((java.util.Map<?, ?>) value);
        }
        return value.toString();
    }

    private static String listToLyrics(List<?> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        StringBuilder result = new StringBuilder();
        StringBuilder currentLine = new StringBuilder();
        int currentTextLength = 0;
        for (Object item : list) {
            String token = alignedItemToToken(item);
            if (token == null || token.trim().isEmpty()) {
                continue;
            }
            if (!isWordAlignmentItem(item) || !isEnhancedWordToken(token)) {
                flushLine(result, currentLine);
                appendLine(result, token.trim());
                currentTextLength = 0;
                continue;
            }
            String word = extractEnhancedWord(token);
            boolean shouldBreak = currentLine.length() > 0 && (currentTextLength >= 18 || endsSentence(word));
            if (shouldBreak) {
                flushLine(result, currentLine);
                currentTextLength = 0;
            }
            currentLine.append(token);
            currentTextLength += word == null ? 1 : Math.max(1, word.length());
        }
        flushLine(result, currentLine);
        return result.length() == 0 ? null : result.toString();
    }

    private static void flushLine(StringBuilder result, StringBuilder currentLine) {
        if (currentLine.length() == 0) {
            return;
        }
        appendLine(result, currentLine.toString());
        currentLine.setLength(0);
    }

    private static void appendLine(StringBuilder result, String line) {
        if (line == null || line.trim().isEmpty()) {
            return;
        }
        if (result.length() > 0) {
            result.append('\n');
        }
        result.append(line.trim());
    }

    private static boolean isEnhancedWordToken(String value) {
        return value.startsWith("[") && value.contains("]{") && value.endsWith("}");
    }

    private static boolean isWordAlignmentItem(Object item) {
        if (!(item instanceof java.util.Map)) {
            return false;
        }
        java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
        return map.containsKey("word") || map.containsKey("token") || map.containsKey("words");
    }

    private static String extractEnhancedWord(String token) {
        int start = token.indexOf("]{");
        if (start < 0) {
            return null;
        }
        int end = token.lastIndexOf('}');
        if (end <= start + 2) {
            return null;
        }
        return token.substring(start + 2, end);
    }

    private static boolean endsSentence(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        char last = value.charAt(value.length() - 1);
        return last == '。' || last == '！' || last == '？' || last == '，' || last == ',' || last == '.' || last == '!' || last == '?';
    }

    private static String mapToLyrics(java.util.Map<?, ?> map) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        String direct = firstNotBlank(textOf(map.get("lyrics")), firstNotBlank(textOf(map.get("text")), textOf(map.get("line"))));
        if (!isBlank(direct)) {
            return direct;
        }
        Object nested = map.get("aligned_lyrics");
        if (nested instanceof List) {
            return listToLyrics((List<?>) nested);
        }
        if (nested instanceof java.util.Map) {
            return mapToLyrics((java.util.Map<?, ?>) nested);
        }
        return null;
    }

    private static String alignedItemToToken(Object item) {
        if (item == null) {
            return null;
        }
        if (item instanceof String) {
            return ((String) item).trim();
        }
        if (!(item instanceof java.util.Map)) {
            return item.toString();
        }
        java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
        Object nestedWords = firstObject(map.get("words"), map.get("tokens"), map.get("segments"));
        String lineText = firstNotBlank(textOf(map.get("line")), firstNotBlank(textOf(map.get("text")), textOf(map.get("sentence"))));
        if (nestedWords instanceof List) {
            String words = wordListToEnhancedLine((List<?>) nestedWords);
            if (!isBlank(words)) {
                String displayText = isBlank(lineText) ? plainTextFromWordList((List<?>) nestedWords) : lineText;
                return isBlank(displayText) ? words : words + displayText;
            }
        }
        String text = firstNotBlank(textOf(map.get("word")), lineText);
        if (isBlank(text)) {
            return null;
        }
        Double start = firstDouble(map.get("start_time"), map.get("startTime"), map.get("start"));
        if (start == null || start < 0d) {
            return text;
        }
        if (map.containsKey("word") || map.containsKey("token")) {
            return "[" + formatTimestamp(Math.round(start * 1000d)) + "]{" + text + "}";
        }
        return "[" + formatTimestamp(Math.round(start * 1000d)) + "]" + text;
    }

    private static String wordListToEnhancedLine(List<?> words) {
        StringBuilder builder = new StringBuilder();
        for (Object item : words) {
            if (!(item instanceof java.util.Map)) {
                continue;
            }
            java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
            String word = firstNotBlank(textOf(map.get("word")), firstNotBlank(textOf(map.get("text")), textOf(map.get("token"))));
            Double start = firstDouble(map.get("start_time"), map.get("startTime"), map.get("start"));
            if (isBlank(word) || start == null || start < 0d) {
                continue;
            }
            builder.append('[')
                    .append(formatTimestamp(Math.round(start * 1000d)))
                    .append("]{")
                    .append(word)
                    .append('}');
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private static String plainTextFromWordList(List<?> words) {
        StringBuilder builder = new StringBuilder();
        for (Object item : words) {
            if (!(item instanceof java.util.Map)) {
                continue;
            }
            java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
            String word = firstNotBlank(textOf(map.get("word")), firstNotBlank(textOf(map.get("text")), textOf(map.get("token"))));
            if (!isBlank(word)) {
                builder.append(word);
            }
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private static Object firstObject(Object first, Object second, Object third) {
        if (first != null) {
            return first;
        }
        if (second != null) {
            return second;
        }
        return third;
    }

    private static Double firstDouble(Object first, Object second, Object third) {
        Double value = toDouble(first);
        if (value != null) {
            return value;
        }
        value = toDouble(second);
        if (value != null) {
            return value;
        }
        return toDouble(third);
    }

    private static Double toDouble(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException exception) {
                return null;
            }
        }
        return null;
    }

    private static String formatTimestamp(long timeMs) {
        long totalSeconds = Math.max(0L, timeMs) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        long centiseconds = (Math.max(0L, timeMs) % 1000L) / 10L;
        return String.format(java.util.Locale.CHINA, "%02d:%02d.%02d", minutes, seconds, centiseconds);
    }


    int duration() {
        return duration > 0 ? duration : data == null ? 0 : data.duration;
    }

    String errorMessage() {
        if (data != null && !isBlank(data.errorMessage)) {
            return data.errorMessage;
        }
        return firstNotBlank(firstNotBlank(error_message, errorMessage), firstNotBlank(error, message));
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isAudioUrl(String value) {
        String lower = value == null ? "" : value.toLowerCase(java.util.Locale.US);
        return lower.contains(".mp3") || lower.contains(".ogg") || lower.contains(".wav") || lower.contains(".m4a") || lower.contains("audio");
    }

    private static boolean isImageUrl(String value) {
        String lower = value == null ? "" : value.toLowerCase(java.util.Locale.US);
        return lower.contains(".jpg") || lower.contains(".jpeg") || lower.contains(".png") || lower.contains(".webp") || lower.contains("cover") || lower.contains("image") || lower.contains("artwork");
    }

    private static String firstNotBlank(String first, String second) {
        return first != null && !first.trim().isEmpty() ? first : second == null || second.trim().isEmpty() ? null : second;
    }

    private static String textOf(Object value) {
        return value == null ? null : value.toString();
    }
}

class SonautoStatusData {
    String task_id;
    String generation_id;
    String id;
    String title;
    String audio_url;
    String audioUrl;
    String cover_image_url;
    String coverImageUrl;
    String image_url;
    String imageUrl;
    String artwork_url;
    String artworkUrl;
    String thumbnail_url;
    String thumbnailUrl;
    String cover_url;
    String coverUrl;
    int duration;
    Object aligned_lyrics;
    Object alignedLyrics;
    String lyrics;
    String errorMessage;
    List<String> song_paths;

    String audioUrl() {
        String direct = firstNotBlank(audio_url, audioUrl);
        if (direct != null) {
            return direct;
        }
        if (song_paths != null && !song_paths.isEmpty()) {
            for (String path : song_paths) {
                if (!isBlank(path) && isAudioUrl(path)) {
                    return path;
                }
            }
            return song_paths.get(0);
        }
        return null;
    }

    String coverUrl() {
        String direct = firstNotBlank(firstNotBlank(firstNotBlank(cover_url, coverUrl), firstNotBlank(cover_image_url, coverImageUrl)), firstNotBlank(firstNotBlank(image_url, imageUrl), firstNotBlank(artwork_url, artworkUrl)));
        if (direct != null) {
            return direct;
        }
        if (song_paths != null && !song_paths.isEmpty()) {
            for (String path : song_paths) {
                if (!isBlank(path) && isImageUrl(path)) {
                    return path;
                }
            }
        }
        return null;
    }

    String lyrics() {
        String aligned = alignedLyricsText(aligned_lyrics);
        if (!isBlank(aligned)) {
            return aligned;
        }
        String fallback = alignedLyricsText(alignedLyrics);
        if (!isBlank(fallback)) {
            return fallback;
        }
        return lyrics;
    }

    private static String alignedLyricsText(Object element) {
        if (element == null) {
            return null;
        }
        if (element instanceof String) {
            return ((String) element).trim();
        }
        if (element instanceof List) {
            StringBuilder builder = new StringBuilder();
            for (Object item : (List<?>) element) {
                if (item == null) {
                    continue;
                }
                String line = item.toString().trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(line);
            }
            return builder.length() == 0 ? null : builder.toString();
        }
        if (element instanceof java.util.Map) {
            java.util.Map<?, ?> map = (java.util.Map<?, ?>) element;
            String direct = firstNotBlank(textOf(map.get("lyrics")), firstNotBlank(textOf(map.get("text")), textOf(map.get("line"))));
            if (!isBlank(direct)) {
                return direct;
            }
        }
        return element.toString();
    }

    private static String firstNotBlank(String first, String second) {
        return first != null && !first.trim().isEmpty() ? first : second == null || second.trim().isEmpty() ? null : second;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isAudioUrl(String value) {
        String lower = value == null ? "" : value.toLowerCase(java.util.Locale.US);
        return lower.contains(".mp3") || lower.contains(".ogg") || lower.contains(".wav") || lower.contains(".m4a") || lower.contains("audio");
    }

    private static boolean isImageUrl(String value) {
        String lower = value == null ? "" : value.toLowerCase(java.util.Locale.US);
        return lower.contains(".jpg") || lower.contains(".jpeg") || lower.contains(".png") || lower.contains(".webp") || lower.contains("cover") || lower.contains("image") || lower.contains("artwork");
    }

    private static String textOf(Object value) {
        return value == null ? null : value.toString();
    }
}

class SonautoSong {
    String audio_url;
    String audioUrl;
    String cover_image_url;
    String coverImageUrl;
    String image_url;
    String imageUrl;
    String artwork_url;
    String artworkUrl;
    String thumbnail_url;
    String thumbnailUrl;
    String cover_url;
    String coverUrl;
    Object aligned_lyrics;
    Object alignedLyrics;
    String lyrics;
}
