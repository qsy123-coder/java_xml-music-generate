package com.example.wenxin;

public final class ChatLogic {

    private ChatLogic() {
    }

    public static String titleFromMessage(String message) {
        if (message == null) {
            return "新对话";
        }
        String trimmed = message.trim();
        if (trimmed.isEmpty()) {
            return "新对话";
        }
        return trimmed.length() > 20 ? trimmed.substring(0, 20) + "..." : trimmed;
    }

    public static int nextMessageCount(int currentCount) {
        return currentCount + 2;
    }

    public static String assistantReply(String userMessage) {
        return "收到，你想聊的是：\n" + userMessage + "\n\n这是聊天列表页的占位回复，下一步可以继续接入真实 AI 接口。";
    }
}
