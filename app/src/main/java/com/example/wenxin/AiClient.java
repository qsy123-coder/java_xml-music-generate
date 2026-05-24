package com.example.wenxin;

public interface AiClient {

    interface StreamCallback {
        void onChunk(String chunk);

        void onComplete(String fullContent);

        void onError(Throwable throwable);
    }

    void streamReply(String userMessage, StreamCallback callback);

    void streamReply(String userMessage, StreamCancellationToken token, StreamCallback callback);
}
