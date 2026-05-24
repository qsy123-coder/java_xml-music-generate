package com.example.wenxin;

import com.google.gson.Gson;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SiliconFlowApiTest {

    @Test
    public void chatCompletionRequest_usesDeepSeekUserPromptShape() {
        ChatCompletionRequest request = new ChatCompletionRequest("deepseek-ai/DeepSeek-V3", "生成中文歌词", 0.7, 600);

        assertEquals("deepseek-ai/DeepSeek-V3", request.model);
        assertEquals(1, request.messages.size());
        assertEquals("user", request.messages.get(0).role);
        assertEquals("生成中文歌词", request.messages.get(0).content);
        assertEquals(600, request.max_tokens);
    }

    @Test
    public void chatCompletionResponse_readsFirstChoiceContent() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"歌名：《星光》\"}}]}";

        ChatCompletionResponse response = new Gson().fromJson(json, ChatCompletionResponse.class);

        assertEquals("歌名：《星光》", response.firstContent());
    }

    @Test
    public void emptyChatCompletionResponse_returnsBlankContent() {
        ChatCompletionResponse response = new Gson().fromJson("{}", ChatCompletionResponse.class);

        assertFalse(response.firstContent().contains("歌名"));
        assertEquals("", response.firstContent());
    }
}
