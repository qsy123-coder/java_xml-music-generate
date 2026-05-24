package com.example.wenxin;

import java.util.ArrayList;
import java.util.List;

public class MockAiClient implements AiClient {

    private static final int DEFAULT_CHUNK_SIZE = 8;
    private static final long DEFAULT_CHUNK_DELAY_MS = 35L;
    private final int chunkSize;
    private final long chunkDelayMs;

    public MockAiClient() {
        this(DEFAULT_CHUNK_SIZE, DEFAULT_CHUNK_DELAY_MS);
    }

    public MockAiClient(int chunkSize) {
        this(chunkSize, DEFAULT_CHUNK_DELAY_MS);
    }

    public MockAiClient(int chunkSize, long chunkDelayMs) {
        this.chunkSize = Math.max(1, chunkSize);
        this.chunkDelayMs = Math.max(0L, chunkDelayMs);
    }

    @Override
    public void streamReply(String userMessage, StreamCallback callback) {
        streamReply(userMessage, new StreamCancellationToken(), callback);
    }

    public void streamReply(String userMessage, StreamCancellationToken token, StreamCallback callback) {
        try {
            StringBuilder fullContent = new StringBuilder();
            for (String chunk : buildReplyChunks(userMessage)) {
                if (token.isCancelled()) {
                    return;
                }
                fullContent.append(chunk);
                callback.onChunk(chunk);
                if (token.isCancelled()) {
                    return;
                }
                sleepBriefly();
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

    public List<String> buildReplyChunks(String userMessage) {
        return buildChunks(ChatLogic.assistantReply(userMessage));
    }

    public List<String> buildChunks(String content) {
        List<String> chunks = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            chunks.add("");
            return chunks;
        }
        int start = 0;
        while (start < content.length()) {
            int end = Math.min(content.length(), start + chunkSize);
            chunks.add(content.substring(start, end));
            start = end;
        }
        return chunks;
    }

    private void sleepBriefly() throws InterruptedException {
        if (chunkDelayMs > 0L) {
            Thread.sleep(chunkDelayMs);
        }
    }
}
