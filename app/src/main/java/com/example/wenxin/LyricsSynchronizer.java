package com.example.wenxin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricsSynchronizer {

    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})(?:[\\.:](\\d{1,3}))?]\\s*(.*)");
    private static final Pattern WORD_TOKEN_PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})(?:[\\.:](\\d{1,3}))?]\\{([^}]*)\\}");

    private LyricsSynchronizer() {
    }

    public static List<LyricLine> parse(String lyrics, long durationMs) {
        if (lyrics == null || lyrics.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String compactedLyrics = compactLegacyWordTokenLines(lyrics);
        String[] rawLines = compactedLyrics.split("\\r?\\n");
        List<LyricLine> lines = new ArrayList<>();
        List<String> plainLines = new ArrayList<>();
        boolean hasTimestamp = false;
        for (String rawLine : rawLines) {
            String trimmed = rawLine == null ? "" : rawLine.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            ParsedWordLine wordLine = parseWordLine(trimmed);
            if (wordLine != null) {
                hasTimestamp = true;
                lines.add(wordLine.toLyricLine());
                continue;
            }
            Matcher matcher = TIMESTAMP_PATTERN.matcher(trimmed);
            if (matcher.matches()) {
                hasTimestamp = true;
                long minute = parseLong(matcher.group(1));
                long second = parseLong(matcher.group(2));
                long fraction = parseFraction(matcher.group(3));
                long timeMs = minute * 60_000L + second * 1_000L + fraction;
                lines.add(new LyricLine(timeMs, safeText(matcher.group(4)), true));
            } else {
                plainLines.add(trimmed);
            }
        }
        if (hasTimestamp) {
            return lines;
        }
        if (plainLines.isEmpty()) {
            return Collections.emptyList();
        }
        long step = plainLines.size() <= 1 ? 0L : Math.max(1L, durationMs / plainLines.size());
        for (int i = 0; i < plainLines.size(); i++) {
            lines.add(new LyricLine(step * i, plainLines.get(i), false));
        }
        return lines;
    }

    public static List<LyricLine> parseMerged(String fullLyrics, String alignedLyrics, long durationMs) {
        List<LyricLine> fullLines = parse(fullLyrics, durationMs);
        List<LyricLine> alignedLines = parse(alignedLyrics, durationMs);
        if (fullLines.isEmpty()) {
            return alignedLines;
        }
        if (alignedLines.isEmpty()) {
            return fullLines;
        }
        List<LyricLine.LyricWord> alignedWords = flattenWords(alignedLines);
        List<LyricLine> result = new ArrayList<>();
        int wordCursor = 0;
        long fallbackStep = fullLines.size() <= 1 ? 0L : Math.max(1L, durationMs / fullLines.size());
        for (int i = 0; i < fullLines.size(); i++) {
            LyricLine source = fullLines.get(i);
            String text = safeText(source.getText());
            if (text.isEmpty()) {
                continue;
            }
            WordMatch match = takeMatchingWords(text, alignedWords, wordCursor);
            if (match != null && !match.words.isEmpty()) {
                wordCursor = match.nextIndex;
                result.add(new LyricLine(match.words.get(0).getTimeMs(), text, true, match.words));
                continue;
            }
            long timeMs = source.hasTimestamp() ? source.getTimeMs() : fallbackStep * i;
            result.add(new LyricLine(timeMs, text, source.hasTimestamp()));
        }
        return result;
    }

    public static int findCurrentIndex(List<LyricLine> lines, long positionMs) {
        if (lines == null || lines.isEmpty()) {
            return -1;
        }
        int currentIndex = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (positionMs >= lines.get(i).getTimeMs()) {
                currentIndex = i;
            } else {
                break;
            }
        }
        return currentIndex;
    }

    public static int findCurrentWordIndex(List<LyricLine.LyricWord> words, long positionMs) {
        if (words == null || words.isEmpty()) {
            return -1;
        }
        int currentIndex = 0;
        for (int i = 0; i < words.size(); i++) {
            if (positionMs >= words.get(i).getTimeMs()) {
                currentIndex = i;
            } else {
                break;
            }
        }
        return currentIndex;
    }

    public static String formatTime(long timeMs) {
        long totalSeconds = Math.max(0L, timeMs) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.CHINA, "%02d:%02d", minutes, seconds);
    }

    private static List<LyricLine.LyricWord> flattenWords(List<LyricLine> lines) {
        List<LyricLine.LyricWord> words = new ArrayList<>();
        for (LyricLine line : lines) {
            if (line == null) {
                continue;
            }
            if (line.hasWordTiming()) {
                words.addAll(line.getWords());
            } else if (!safeText(line.getText()).isEmpty() && line.hasTimestamp()) {
                words.add(new LyricLine.LyricWord(line.getTimeMs(), line.getText()));
            }
        }
        return words;
    }

    private static WordMatch takeMatchingWords(String lineText, List<LyricLine.LyricWord> words, int startIndex) {
        if (isBlank(lineText) || words == null || words.isEmpty() || startIndex >= words.size()) {
            return null;
        }
        String normalizedLine = normalizeLyricText(lineText);
        if (normalizedLine.isEmpty()) {
            return null;
        }
        StringBuilder joined = new StringBuilder();
        List<LyricLine.LyricWord> matched = new ArrayList<>();
        for (int i = startIndex; i < words.size(); i++) {
            LyricLine.LyricWord word = words.get(i);
            String normalizedWord = normalizeLyricText(word == null ? "" : word.getText());
            if (normalizedWord.isEmpty()) {
                continue;
            }
            joined.append(normalizedWord);
            matched.add(word);
            String joinedText = joined.toString();
            if (normalizedLine.equals(joinedText) || normalizedLine.startsWith(joinedText)) {
                if (normalizedLine.equals(joinedText)) {
                    return new WordMatch(matched, i + 1);
                }
                continue;
            }
            if (joinedText.contains(normalizedLine) && !matched.isEmpty()) {
                return new WordMatch(matched, i + 1);
            }
            if (joinedText.length() > normalizedLine.length() + 6) {
                break;
            }
        }
        return null;
    }

    private static String normalizeLyricText(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c) || isPunctuation(c)) {
                continue;
            }
            builder.append(Character.toLowerCase(c));
        }
        return builder.toString();
    }

    private static boolean isPunctuation(char c) {
        return "，。！？、；：,.!?;:（）()《》<>【】[]\"'“”‘’…—-".indexOf(c) >= 0;
    }

    private static String compactLegacyWordTokenLines(String lyrics) {
        String[] rawLines = lyrics.split("\\r?\\n");
        StringBuilder result = new StringBuilder();
        StringBuilder currentLine = new StringBuilder();
        int currentTextLength = 0;
        for (String rawLine : rawLines) {
            String trimmed = rawLine == null ? "" : rawLine.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Matcher matcher = WORD_TOKEN_PATTERN.matcher(trimmed);
            boolean singleWordToken = matcher.matches();
            if (!singleWordToken) {
                flushCompactedLine(result, currentLine);
                appendCompactedLine(result, trimmed);
                currentTextLength = 0;
                continue;
            }
            String word = safeText(matcher.group(4));
            if (currentLine.length() > 0 && currentTextLength >= 18) {
                flushCompactedLine(result, currentLine);
                currentTextLength = 0;
            }
            currentLine.append(trimmed);
            currentTextLength += Math.max(1, word.length());
        }
        flushCompactedLine(result, currentLine);
        return result.length() == 0 ? lyrics : result.toString();
    }

    private static void flushCompactedLine(StringBuilder result, StringBuilder currentLine) {
        if (currentLine.length() == 0) {
            return;
        }
        appendCompactedLine(result, currentLine.toString());
        currentLine.setLength(0);
    }

    private static void appendCompactedLine(StringBuilder result, String line) {
        if (line == null || line.trim().isEmpty()) {
            return;
        }
        if (result.length() > 0) {
            result.append('\n');
        }
        result.append(line.trim());
    }

    private static ParsedWordLine parseWordLine(String line) {
        Matcher matcher = WORD_TOKEN_PATTERN.matcher(line);
        List<LyricLine.LyricWord> words = new ArrayList<>();
        int cursor = 0;
        long firstTime = -1L;
        StringBuilder fallbackText = new StringBuilder();
        boolean foundToken = false;
        while (matcher.find()) {
            foundToken = true;
            long timeMs = parseLong(matcher.group(1)) * 60_000L + parseLong(matcher.group(2)) * 1_000L + parseFraction(matcher.group(3));
            String word = safeText(matcher.group(4));
            if (word.isEmpty()) {
                continue;
            }
            if (firstTime < 0L) {
                firstTime = timeMs;
            }
            words.add(new LyricLine.LyricWord(timeMs, word));
            fallbackText.append(word);
            cursor = matcher.end();
        }
        if (!foundToken || words.isEmpty()) {
            return null;
        }
        String trailing = safeText(line.substring(cursor));
        String displayText = trailing.isEmpty() ? fallbackText.toString().trim() : trailing;
        if (displayText.isEmpty()) {
            displayText = fallbackText.toString().trim();
        }
        return new ParsedWordLine(firstTime < 0L ? 0L : firstTime, displayText, words);
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    private static long parseFraction(String value) {
        if (value == null || value.isEmpty()) {
            return 0L;
        }
        String normalized = value;
        if (normalized.length() == 1) {
            normalized += "00";
        } else if (normalized.length() == 2) {
            normalized += "0";
        } else if (normalized.length() > 3) {
            normalized = normalized.substring(0, 3);
        }
        return parseLong(normalized);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private static final class WordMatch {
        private final List<LyricLine.LyricWord> words;
        private final int nextIndex;

        private WordMatch(List<LyricLine.LyricWord> words, int nextIndex) {
            this.words = words;
            this.nextIndex = nextIndex;
        }
    }

    private static final class ParsedWordLine {
        private final long timeMs;
        private final String text;
        private final List<LyricLine.LyricWord> words;

        private ParsedWordLine(long timeMs, String text, List<LyricLine.LyricWord> words) {
            this.timeMs = timeMs;
            this.text = text;
            this.words = words;
        }

        private LyricLine toLyricLine() {
            return new LyricLine(timeMs, text, true, words);
        }
    }
}
