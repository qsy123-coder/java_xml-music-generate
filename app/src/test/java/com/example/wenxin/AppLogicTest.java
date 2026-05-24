package com.example.wenxin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AppLogicTest {

    @Test
    public void promptForTool_returnsExpectedChinesePrompt() {
        assertTrue(ToolPrompts.forTool("解题老师").contains("一步一步讲解"));
        assertTrue(ToolPrompts.forTool("AI PPT").contains("PPT"));
        assertTrue(ToolPrompts.forTool("魔法视频").contains("视频"));
    }

    @Test
    public void titleFromMessage_truncatesLongInput() {
        String title = ChatLogic.titleFromMessage("这是一个非常非常非常非常非常长的用户问题，需要被截断");
        assertEquals("这是一个非常非常非常非常非常长的用户问题...", title);
    }

    @Test
    public void nextMessageCount_doesNotDoubleCountFirstConversation() {
        assertEquals(2, ChatLogic.nextMessageCount(0));
        assertEquals(4, ChatLogic.nextMessageCount(2));
    }
}
