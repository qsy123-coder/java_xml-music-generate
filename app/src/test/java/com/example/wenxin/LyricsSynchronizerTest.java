package com.example.wenxin;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LyricsSynchronizerTest {

    @Test
    public void parseTimedLyrics_keepsTimestampAndText() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]第一句\n[00:05.50]第二句", 120000L);

        assertEquals(2, lines.size());
        assertEquals(1000L, lines.get(0).getTimeMs());
        assertEquals("第一句", lines.get(0).getText());
        assertEquals(5500L, lines.get(1).getTimeMs());
        assertTrue(lines.get(1).hasTimestamp());
    }

    @Test
    public void parseWordTimedLyrics_extractsWordTiming() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]{我}[00:01.40]{们}[00:01.80]{走}", 120000L);

        assertEquals(1, lines.size());
        assertTrue(lines.get(0).hasWordTiming());
        assertEquals(3, lines.get(0).getWords().size());
        assertEquals(1000L, lines.get(0).getWords().get(0).getTimeMs());
        assertEquals("我们走", lines.get(0).getText());
    }

    @Test
    public void parseMultipleWordTimedLyrics_compactsAdjacentTokens() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]{我}[00:01.20]{们}[00:01.40]{去}[00:01.60]{远}[00:01.80]{方}", 120000L);

        assertEquals(1, lines.size());
        assertTrue(lines.get(0).hasWordTiming());
        assertEquals("我们去远方", lines.get(0).getText());
    }

    @Test
    public void parsePlainLyrics_distributesByDuration() {
        List<LyricLine> lines = LyricsSynchronizer.parse("第一句\n第二句\n第三句", 90000L);

        assertEquals(3, lines.size());
        assertEquals(0L, lines.get(0).getTimeMs());
        assertEquals(30000L, lines.get(1).getTimeMs());
        assertEquals(60000L, lines.get(2).getTimeMs());
        assertFalse(lines.get(0).hasTimestamp());
    }

    @Test
    public void findCurrentWordIndex_returnsNearestPreviousWord() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]{我}[00:01.40]{们}[00:01.80]{走}", 120000L);

        assertEquals(0, LyricsSynchronizer.findCurrentWordIndex(lines.get(0).getWords(), 1100L));
        assertEquals(1, LyricsSynchronizer.findCurrentWordIndex(lines.get(0).getWords(), 1500L));
        assertEquals(2, LyricsSynchronizer.findCurrentWordIndex(lines.get(0).getWords(), 1900L));
    }

    @Test
    public void findCurrentIndex_returnsNearestPreviousLine() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]第一句\n[00:05.00]第二句\n[00:10.00]第三句", 20000L);

        assertEquals(0, LyricsSynchronizer.findCurrentIndex(lines, 0L));
        assertEquals(0, LyricsSynchronizer.findCurrentIndex(lines, 2000L));
        assertEquals(1, LyricsSynchronizer.findCurrentIndex(lines, 7000L));
        assertEquals(2, LyricsSynchronizer.findCurrentIndex(lines, 15000L));
    }

    @Test
    public void formatTime_doesNotTriggerRegexInitializerCrash() {
        assertEquals("02:03", LyricsSynchronizer.formatTime(123000L));
    }

    @Test
    public void parseMerged_usesFullLyricsWithAlignedWordTiming() {
        String fullLyrics = "我们出发\n去远方";
        String alignedLyrics = "[00:01.00]{我}[00:01.20]{们}[00:01.40]{出}[00:01.60]{发}[00:03.00]{去}[00:03.30]{远}[00:03.60]{方}";

        List<LyricLine> lines = LyricsSynchronizer.parseMerged(fullLyrics, alignedLyrics, 10000L);

        assertEquals(2, lines.size());
        assertEquals("我们出发", lines.get(0).getText());
        assertEquals(4, lines.get(0).getWords().size());
        assertEquals(1000L, lines.get(0).getTimeMs());
        assertEquals("去远方", lines.get(1).getText());
        assertEquals(3, lines.get(1).getWords().size());
        assertEquals(3000L, lines.get(1).getTimeMs());
    }

    @Test
    public void parseWordTimedLyrics_acceptsClosingBraceOnAndroidRegex() {
        List<LyricLine> lines = LyricsSynchronizer.parse("[00:01.00]{星}[00:01.40]{尘}", 120000L);

        assertEquals(1, lines.size());
        assertTrue(lines.get(0).hasWordTiming());
        assertEquals("星尘", lines.get(0).getText());
    }
}
