package com.example.wenxin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RealAiClientTest {

    @Test
    public void chatStreamRequest_includesStreamAndMessages() {
        RealAiClient.ChatStreamRequest request = RealAiClient.ChatStreamRequest.singleUser("test-model", "你好");
        JsonObject json = JsonParser.parseString(new Gson().toJson(request)).getAsJsonObject();

        assertEquals("test-model", json.get("model").getAsString());
        assertTrue(json.get("stream").getAsBoolean());
        assertEquals("system", json.getAsJsonArray("messages").get(0).getAsJsonObject().get("role").getAsString());
        assertEquals("user", json.getAsJsonArray("messages").get(1).getAsJsonObject().get("role").getAsString());
        assertEquals("你好", json.getAsJsonArray("messages").get(1).getAsJsonObject().get("content").getAsString());
    }

    @Test
    public void chatStreamRequest_keepsMultiTurnContext() {
        java.util.List<ChatMessage> history = new java.util.ArrayList<>();
        history.add(new ChatMessage("上一轮问题", true));
        history.add(new ChatMessage("上一轮回答", false));
        history.add(new ChatMessage("当前问题", true));

        RealAiClient.ChatStreamRequest request = RealAiClient.ChatStreamRequest.fromMessages("test-model", history);
        JsonObject json = JsonParser.parseString(new Gson().toJson(request)).getAsJsonObject();

        assertEquals(4, json.getAsJsonArray("messages").size());
        assertEquals("user", json.getAsJsonArray("messages").get(1).getAsJsonObject().get("role").getAsString());
        assertEquals("assistant", json.getAsJsonArray("messages").get(2).getAsJsonObject().get("role").getAsString());
        assertEquals("当前问题", json.getAsJsonArray("messages").get(3).getAsJsonObject().get("content").getAsString());
    }
}
