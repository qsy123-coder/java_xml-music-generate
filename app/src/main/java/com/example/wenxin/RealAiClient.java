package com.example.wenxin;

import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class RealAiClient implements AiClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String DEFAULT_MODEL = "deepseek-ai/DeepSeek-V3";
    private static final Gson GSON = new Gson();

    private final OkHttpClient client;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public RealAiClient(String baseUrl, String apiKey) {
        this(baseUrl, apiKey, DEFAULT_MODEL);
    }

    public RealAiClient(String baseUrl, String apiKey, String model) {
        this.baseUrl = ensureTrailingSlash(baseUrl == null ? "" : baseUrl.trim());
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.trim().isEmpty() ? DEFAULT_MODEL : model.trim();
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .callTimeout(0, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    @Override
    public void streamReply(String userMessage, StreamCallback callback) {
        streamReply(userMessage, new StreamCancellationToken(), callback);
    }

    public void streamReply(String userMessage, StreamCancellationToken token, StreamCallback callback) {
        streamReply(buildSingleUserHistory(userMessage), token, callback);
    }

    public void streamReply(List<ChatMessage> history, StreamCancellationToken token, StreamCallback callback) {
        StringBuilder fullContent = new StringBuilder();
        try {
            if (!isConfigured()) {
                throw new IOException("大模型配置缺失");
            }
            ChatStreamRequest requestBody = ChatStreamRequest.fromMessages(model, history);
            Request request = new Request.Builder()
                    .url(baseUrl + "chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Accept", "text/event-stream")
                    .header("Content-Type", "application/json")
                    .post(RequestBody.create(GSON.toJson(requestBody), JSON))
                    .build();
            try (Response response = client.newCall(request).execute()) {
                if (token.isCancelled()) {
                    return;
                }
                if (!response.isSuccessful()) {
                    throw new IOException("大模型对话请求失败：HTTP " + response.code());
                }
                ResponseBody body = response.body();
                if (body == null) {
                    throw new IOException("大模型对话响应为空");
                }
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(body.byteStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (token.isCancelled()) {
                            return;
                        }
                        SseChatStreamParser.Event event = SseChatStreamParser.parseLine(line);
                        if (event.isDone()) {
                            break;
                        }
                        if (event.hasContent()) {
                            fullContent.append(event.content());
                            callback.onChunk(event.content());
                        }
                    }
                }
            }
            if (!token.isCancelled()) {
                callback.onComplete(fullContent.toString());
            }
        } catch (Throwable throwable) {
            if (!token.isCancelled()) {
                callback.onError(throwable);
            }
        }
    }

    private boolean isConfigured() {
        return !baseUrl.trim().isEmpty() && !apiKey.trim().isEmpty();
    }

    private static List<ChatMessage> buildSingleUserHistory(String userMessage) {
        List<ChatMessage> history = new ArrayList<>();
        history.add(new ChatMessage(userMessage == null ? "" : userMessage, true));
        return history;
    }

    private static String ensureTrailingSlash(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        return value.endsWith("/") ? value : value + "/";
    }

    static final class ChatStreamRequest {
        final String model;
        final List<ChatMessageRequest> messages;
        final double temperature;
        final boolean stream;

        private ChatStreamRequest(String model, List<ChatMessageRequest> messages, double temperature, boolean stream) {
            this.model = model;
            this.messages = messages;
            this.temperature = temperature;
            this.stream = stream;
        }

        static ChatStreamRequest singleUser(String model, String userMessage) {
            List<ChatMessage> history = new ArrayList<>();
            history.add(new ChatMessage(userMessage == null ? "" : userMessage, true));
            return fromMessages(model, history);
        }

        static ChatStreamRequest fromMessages(String model, List<ChatMessage> history) {
            List<ChatMessageRequest> messages = new ArrayList<>();
            messages.add(new ChatMessageRequest("system", "你是文心，一个中文 AI 助手。回答要自然、清晰、简洁，必要时给出步骤。"));
            if (history != null) {
                int start = Math.max(0, history.size() - 12);
                for (int i = start; i < history.size(); i++) {
                    ChatMessage item = history.get(i);
                    if (item == null || item.getContent() == null || item.getContent().trim().isEmpty()) {
                        continue;
                    }
                    messages.add(new ChatMessageRequest(item.isUser() ? "user" : "assistant", item.getContent().trim()));
                }
            }
            return new ChatStreamRequest(model, messages, 0.7, true);
        }
    }
}
