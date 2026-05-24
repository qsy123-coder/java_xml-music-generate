package com.example.wenxin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LyricLine {

    private final long timeMs;
    private final String text;
    private final boolean hasTimestamp;
    private final List<LyricWord> words;

    public LyricLine(long timeMs, String text, boolean hasTimestamp) {
        this(timeMs, text, hasTimestamp, Collections.emptyList());
    }

    public LyricLine(long timeMs, String text, boolean hasTimestamp, List<LyricWord> words) {
        this.timeMs = timeMs;
        this.text = text == null ? "" : text;
        this.hasTimestamp = hasTimestamp;
        this.words = words == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(words));
    }

    public long getTimeMs() {
        return timeMs;
    }

    public String getText() {
        return text;
    }

    public boolean hasTimestamp() {
        return hasTimestamp;
    }

    public List<LyricWord> getWords() {
        return words;
    }

    public boolean hasWordTiming() {
        return !words.isEmpty();
    }

    public static final class LyricWord {
        private final long timeMs;
        private final String text;

        public LyricWord(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text == null ? "" : text;
        }

        public long getTimeMs() {
            return timeMs;
        }

        public String getText() {
            return text;
        }
    }
}
