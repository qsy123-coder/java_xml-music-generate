package com.example.wenxin;

public final class MusicGenerationLogic {

    private MusicGenerationLogic() {
    }

    public static boolean isValidDescription(String description) {
        return description != null && description.trim().length() >= 4;
    }

    public static String buildLyricsPrompt(String description, String style) {
        String safeDescription = description == null ? "" : description.trim();
        String safeStyle = normalizeStyle(style);
        return "请根据以下歌曲描述和风格，创作一首可直接交给 AI 音乐模型演唱的完整中文歌词。\n"
                + "歌曲描述：" + safeDescription + "\n"
                + "音乐风格：" + safeStyle + "\n\n"
                + "硬性要求：\n"
                + "1. 只输出歌名和可演唱歌词，不要输出任何编曲建议、情绪说明、创作说明、制作说明、旁白或解释。\n"
                + "2. 歌词正文不要写“主歌：”“副歌：”“桥段：”“结尾：”等段落标签。\n"
                + "3. 歌词长度要适合约 3 分钟完整歌曲，至少 24 行，包含主歌、预副歌、副歌重复、桥段和结尾的内容。\n"
                + "4. 每行只写一句可唱歌词，不要写乐器、伴奏、音色、鼓点、solo、和声等制作描述。\n"
                + "5. 第一行格式为“歌名：《标题》”，从第二行开始全部必须是可直接演唱的歌词。\n"
                + "6. 围绕用户描述展开，不要跑题，风格贴合“" + safeStyle + "”。";
    }

    public static String buildMusicPrompt(String description, String style, String lyrics) {
        return "生成一首完整中文歌曲，风格为" + normalizeStyle(style)
                + "，主题为" + (description == null ? "用户灵感" : description.trim())
                + "。只能演唱 lyrics 字段中的歌词，不要把 prompt、风格说明或制作描述唱出来。";
    }

    public static String extractTitle(String lyrics, String fallbackDescription) {
        if (lyrics != null) {
            String[] lines = lyrics.split("\\n");
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.startsWith("歌名")) {
                    String title = trimmed.replace("歌名", "").replace("：", "").replace(":", "").trim();
                    if (!title.isEmpty()) {
                        return title.replace("《", "").replace("》", "");
                    }
                }
            }
        }
        String fallback = fallbackDescription == null || fallbackDescription.trim().isEmpty() ? "AI生成歌曲" : fallbackDescription.trim();
        return fallback.length() > 14 ? fallback.substring(0, 14) : fallback;
    }

    public static String generateMockLyrics(String description, String style) {
        String safeDescription = description == null ? "未命名灵感" : description.trim();
        return "歌名：《" + extractTitle(null, safeDescription) + "》\n"
                + "把" + safeDescription + "写进晚风经过的街，\n"
                + "霓虹落在心口，像没说出口的约。\n"
                + "时间轻轻翻页，回忆在耳边重叠，\n"
                + "我用一段旋律，等你靠近这个季节。\n"
                + "如果爱会发光，就让它照亮远方，\n"
                + "在人海中央，唱到眼眶滚烫。\n"
                + "每一次回望，都像星河落在肩上，\n"
                + "把孤单收藏，换成明天的晴朗。\n"
                + "我听见风在唱，唱你给过的愿望，\n"
                + "穿过漫长夜色，仍然温柔滚烫。\n"
                + "如果爱会发光，就让它照亮远方，\n"
                + "在人海中央，唱到眼眶滚烫。\n"
                + "所有错过都变成和声，陪我抵达天亮。\n"
                + "等最后一颗星落下，我还记得你的模样。";
    }

    public static String generateMockResult(String description, String style) {
        String safeDescription = description == null ? "未命名灵感" : description.trim();
        String safeStyle = normalizeStyle(style);
        return "歌曲标题：《" + extractTitle(null, safeDescription) + "》\n"
                + "音乐风格：" + safeStyle + "\n"
                + "生成状态：创作完成\n\n"
                + "歌词片段：\n"
                + "在旋律里写下故事的开场，\n"
                + "让每一次心跳都跟着节拍发光，\n"
                + "如果回忆有声音，\n"
                + "它会唱成今晚的月亮。";
    }

    public static String cleanPlayableLyrics(String lyrics) {
        if (lyrics == null || lyrics.trim().isEmpty()) {
            return "";
        }
        StringBuilder cleaned = new StringBuilder();
        boolean skippingInstructionBlock = false;
        String[] lines = lyrics.replace("\r", "").split("\n");
        for (String line : lines) {
            String trimmed = line == null ? "" : line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (isLyricSectionLabel(trimmed)) {
                skippingInstructionBlock = false;
                continue;
            }
            if (isNonLyricInstructionHeader(trimmed)) {
                skippingInstructionBlock = isBareInstructionHeader(trimmed);
                continue;
            }
            if (skippingInstructionBlock) {
                continue;
            }
            if (isSongTitleLine(trimmed) || isLikelyArrangementText(trimmed)) {
                continue;
            }
            if (cleaned.length() > 0) {
                cleaned.append('\n');
            }
            cleaned.append(trimmed);
        }
        return cleaned.toString();
    }

    public static boolean hasNonLyricInstruction(String lyrics) {
        if (lyrics == null || lyrics.trim().isEmpty()) {
            return false;
        }
        String[] lines = lyrics.replace("\r", "").split("\n");
        for (String line : lines) {
            String trimmed = line == null ? "" : line.trim();
            if (isNonLyricInstructionHeader(trimmed) || isLikelyArrangementText(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSongTitleLine(String line) {
        return line.startsWith("歌名") || line.startsWith("歌曲标题") || line.startsWith("标题");
    }

    private static boolean isLyricSectionLabel(String line) {
        String normalized = line.replace("：", ":").trim();
        return normalized.equals("主歌:")
                || normalized.equals("副歌:")
                || normalized.equals("预副歌:")
                || normalized.equals("桥段:")
                || normalized.equals("结尾:")
                || normalized.equals("尾声:")
                || normalized.equals("Verse:")
                || normalized.equals("Chorus:")
                || normalized.equals("Bridge:")
                || normalized.equals("Outro:");
    }

    private static boolean isNonLyricInstructionHeader(String line) {
        return line.startsWith("情绪说明")
                || line.startsWith("编曲建议")
                || line.startsWith("创作说明")
                || line.startsWith("风格说明")
                || line.startsWith("制作建议")
                || line.startsWith("Arrangement")
                || line.startsWith("Mood");
    }

    private static boolean isBareInstructionHeader(String line) {
        String normalized = line.replace("：", ":").trim();
        return normalized.equals("情绪说明:")
                || normalized.equals("编曲建议:")
                || normalized.equals("创作说明:")
                || normalized.equals("风格说明:")
                || normalized.equals("制作建议:")
                || normalized.equals("Arrangement:")
                || normalized.equals("Mood:");
    }

    private static boolean isLikelyArrangementText(String line) {
        int hits = 0;
        hits += containsAny(line, "伴奏", "弦乐", "铺底", "音色", "鼓点") ? 1 : 0;
        hits += containsAny(line, "solo", "Solo", "间奏加入", "副歌部分", "主歌加入") ? 1 : 0;
        hits += containsAny(line, "编曲", "制作", "推进情绪", "烘托", "点缀") ? 1 : 0;
        return hits >= 2;
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeStyle(String style) {
        return style == null || style.trim().isEmpty() ? "流行" : style.trim();
    }
}
