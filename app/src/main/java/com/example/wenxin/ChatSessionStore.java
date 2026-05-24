package com.example.wenxin;

import java.util.ArrayList;
import java.util.List;

public final class ChatSessionStore {

    private static final List<ChatMessage> messages = new ArrayList<>();

    private ChatSessionStore() {
    }

    public static boolean hasMessages() {
        return !messages.isEmpty();
    }

    public static List<ChatMessage> snapshot() {
        return new ArrayList<>(messages);
    }

    public static void replaceAll(List<ChatMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
    }

    public static void clear() {
        messages.clear();
    }
}
