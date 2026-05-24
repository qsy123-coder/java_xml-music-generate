package com.example.wenxin;

public final class ToolPrompts {

    private ToolPrompts() {
    }

    public static String forTool(String toolName) {
        if ("魔法图片".equals(toolName)) {
            return "请帮我生成一张有创意的图片。主题是：";
        }
        if ("魔法视频".equals(toolName)) {
            return "请帮我把下面的图片或想法生成视频创意方案：";
        }
        if ("解题老师".equals(toolName)) {
            return "请像解题老师一样，一步一步讲解这道题：";
        }
        if ("故事大王".equals(toolName)) {
            return "请给我创作一个适合孩子听的有趣故事，主题是：";
        }
        if ("放心写".equals(toolName)) {
            return "请帮我写一篇结构清晰、表达自然、可信可靠的内容。主题是：";
        }
        if ("AI PPT".equals(toolName)) {
            return "请帮我生成一份 PPT 大纲，要求表达精准、结构清晰。主题是：";
        }
        if ("翻译".equals(toolName)) {
            return "请帮我翻译下面这段内容，并尽量保持自然表达：";
        }
        return "请帮我完成这个任务：";
    }
}
