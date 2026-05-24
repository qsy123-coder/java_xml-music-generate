package com.example.wenxin;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StreamCancellationTest {

    @Test
    public void cancellationToken_stopsMockStreamBeforeComplete() {
        MockAiClient client = new MockAiClient(4, 0L);
        StreamCancellationToken token = new StreamCancellationToken();
        List<String> chunks = new ArrayList<>();
        boolean[] completed = {false};

        client.streamReply("请写一个很长的回复", token, new AiClient.StreamCallback() {
            @Override
            public void onChunk(String chunk) {
                chunks.add(chunk);
                token.cancel();
            }

            @Override
            public void onComplete(String fullContent) {
                completed[0] = true;
            }

            @Override
            public void onError(Throwable throwable) {
            }
        });

        assertFalse(completed[0]);
        assertTrue(token.isCancelled());
        assertTrue(chunks.size() <= 1);
    }
}
