package com.example.wenxin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class SseChatStreamParser {

    private SseChatStreamParser() {
    }

    public static Event parseLine(String line) {
        if (line == null) {
            return Event.empty();
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty() || !trimmed.startsWith("data:")) {
            return Event.empty();
        }
        String payload = trimmed.substring("data:".length()).trim();
        if (payload.isEmpty()) {
            return Event.empty();
        }
        if ("[DONE]".equals(payload)) {
            return Event.done();
        }
        try {
            JsonElement element = JsonParser.parseString(payload);
            if (!element.isJsonObject()) {
                return Event.empty();
            }
            String content = extractContent(element.getAsJsonObject());
            return content == null || content.isEmpty() ? Event.empty() : Event.content(content);
        } catch (RuntimeException exception) {
            return Event.empty();
        }
    }

    private static String extractContent(JsonObject object) {
        if (object.has("content") && !object.get("content").isJsonNull()) {
            return object.get("content").getAsString();
        }
        if (object.has("text") && !object.get("text").isJsonNull()) {
            return object.get("text").getAsString();
        }
        if (!object.has("choices") || !object.get("choices").isJsonArray()) {
            return null;
        }
        JsonArray choices = object.getAsJsonArray("choices");
        if (choices.size() == 0 || !choices.get(0).isJsonObject()) {
            return null;
        }
        JsonObject choice = choices.get(0).getAsJsonObject();
        String delta = nestedContent(choice, "delta");
        if (delta != null) {
            return delta;
        }
        String message = nestedContent(choice, "message");
        if (message != null) {
            return message;
        }
        if (choice.has("text") && !choice.get("text").isJsonNull()) {
            return choice.get("text").getAsString();
        }
        return null;
    }

    private static String nestedContent(JsonObject parent, String key) {
        if (!parent.has(key) || parent.get(key).isJsonNull() || !parent.get(key).isJsonObject()) {
            return null;
        }
        JsonObject object = parent.getAsJsonObject(key);
        if (object.has("content") && !object.get("content").isJsonNull()) {
            return object.get("content").getAsString();
        }
        return null;
    }

    public static final class Event {
        private final String content;
        private final boolean done;

        private Event(String content, boolean done) {
            this.content = content == null ? "" : content;
            this.done = done;
        }

        public static Event empty() {
            return new Event("", false);
        }

        public static Event content(String content) {
            return new Event(content, false);
        }

        public static Event done() {
            return new Event("", true);
        }

        public String content() {
            return content;
        }

        public boolean hasContent() {
            return !content.isEmpty();
        }

        public boolean isDone() {
            return done;
        }
    }
}
