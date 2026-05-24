package com.example.wenxin;

import java.io.Serializable;

public class ChatMessage implements Serializable {

    private String content;
    private final boolean isUser;

    public ChatMessage(String content, boolean isUser) {
        this.content = content;
        this.isUser = isUser;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void appendContent(String chunk) {
        this.content = this.content + chunk;
    }

    public boolean isUser() {
        return isUser;
    }
}
