package com.example.wenxin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MusicGenerationLogicTest {

    @Test
    public void validateDescription_rejectsBlankInput() {
        assertFalse(MusicGenerationLogic.isValidDescription("   "));
        assertTrue(MusicGenerationLogic.isValidDescription("七天爱情故事，周杰伦风格"));
    }

    @Test
    public void cleanPlayableLyrics_removesArrangementAndMoodInstructions() {
        String raw = "歌名：烟火纪\n"
                + "主歌：\n"
                + "铜锣巷尾的旧书店 泛黄扉页写满从前\n"
                + "情绪说明：以烟火易冷的意象贯穿，呈现繁华褪去后的怅惘感。\n"
                + "副歌：\n"
                + "我们之间 隔着七天的时差\n"
                + "编曲建议：前奏用钢琴琶音模拟星火升空。";

        String cleaned = MusicGenerationLogic.cleanPlayableLyrics(raw);

        assertFalse(cleaned.contains("情绪说明"));
        assertFalse(cleaned.contains("编曲建议"));
        assertFalse(cleaned.contains("歌名"));
        assertFalse(cleaned.contains("主歌"));
        assertFalse(cleaned.contains("副歌"));
        assertTrue(cleaned.contains("铜锣巷尾的旧书店"));
        assertTrue(cleaned.contains("我们之间"));
    }

    @Test
    public void cleanPlayableLyrics_removesBareArrangementSentenceInsideInstructionBlock() {
        String raw = "主歌：\n"
                + "铜锣巷尾的旧书店 泛黄扉页写满从前\n"
                + "编曲建议：\n"
                + "轻快的钢琴伴奏搭配弦乐铺底，加入八音盒音色点缀，副歌部分用鼓点推进情绪，间奏加入吉他solo增强流行感。\n"
                + "副歌：\n"
                + "我们之间 隔着七天的时差";

        String cleaned = MusicGenerationLogic.cleanPlayableLyrics(raw);

        assertFalse(cleaned.contains("钢琴伴奏"));
        assertFalse(cleaned.contains("吉他solo"));
        assertTrue(cleaned.contains("铜锣巷尾的旧书店"));
        assertTrue(cleaned.contains("我们之间"));
    }

    @Test
    public void cleanPlayableLyrics_removesLikelyArrangementSentenceWithoutHeader() {
        String cleaned = MusicGenerationLogic.cleanPlayableLyrics("轻快的钢琴伴奏搭配弦乐铺底，加入八音盒音色点缀，副歌部分用鼓点推进情绪，间奏加入吉他solo增强流行感。\n我们之间 隔着七天的时差");

        assertFalse(cleaned.contains("钢琴伴奏"));
        assertTrue(cleaned.contains("我们之间"));
    }

    @Test
    public void cleanPlayableLyrics_returnsEmptyWhenOnlyInstructions() {
        String cleaned = MusicGenerationLogic.cleanPlayableLyrics("情绪说明：忧伤\n编曲建议：钢琴");

        assertEquals("", cleaned);
    }

    @Test
    public void generateResult_containsDescriptionAndStyle() {
        String result = MusicGenerationLogic.generateMockResult("七天爱情故事", "流行");

        assertTrue(result.contains("七天爱情故事"));
        assertTrue(result.contains("流行"));
        assertTrue(result.contains("歌词片段"));
    }
}
