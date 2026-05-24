package com.example.wenxin;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AiClientTest {

    @Test
    public void mockStream_splitsReplyIntoOrderedChunks() {
        MockAiClient client = new MockAiClient(6);
        List<String> chunks = client.buildChunks("你好世界，这是一次流式回复测试");

        assertFalse(chunks.isEmpty());
        assertEquals("你好世界，这是一次流式回复测试", join(chunks));
        for (String chunk : chunks) {
            assertTrue(chunk.length() <= 6);
        }
    }

    @Test
    public void streamReply_usesUnifiedAssistantReply() {
        MockAiClient client = new MockAiClient(8);
        List<String> chunks = client.buildReplyChunks("写一封邮件");
        String content = join(chunks);

        assertTrue(content.contains("写一封邮件"));
        assertTrue(content.contains("真实 AI 接口"));
    }

    private String join(List<String> chunks) {
        StringBuilder builder = new StringBuilder();
        for (String chunk : chunks) {
            builder.append(chunk);
        }
        return builder.toString();
    }
}
