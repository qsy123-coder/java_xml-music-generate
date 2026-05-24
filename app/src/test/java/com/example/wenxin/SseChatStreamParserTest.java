package com.example.wenxin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SseChatStreamParserTest {

    @Test
    public void parseDataLine_extractsOpenAiDeltaContent() {
        SseChatStreamParser.Event event = SseChatStreamParser.parseLine("data: {\"choices\":[{\"delta\":{\"content\":\"你好\"}}]}");

        assertTrue(event.hasContent());
        assertEquals("你好", event.content());
        assertFalse(event.isDone());
    }

    @Test
    public void parseDataLine_extractsMessageContentFallback() {
        SseChatStreamParser.Event event = SseChatStreamParser.parseLine("data: {\"choices\":[{\"message\":{\"content\":\"完整回复\"}}]}");

        assertTrue(event.hasContent());
        assertEquals("完整回复", event.content());
    }

    @Test
    public void parseDataLine_supportsDoneMarker() {
        SseChatStreamParser.Event event = SseChatStreamParser.parseLine("data: [DONE]");

        assertTrue(event.isDone());
        assertFalse(event.hasContent());
    }

    @Test
    public void parseNonDataLine_ignoresLine() {
        SseChatStreamParser.Event event = SseChatStreamParser.parseLine("event: ping");

        assertFalse(event.isDone());
        assertFalse(event.hasContent());
    }
}
