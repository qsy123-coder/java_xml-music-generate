package com.example.wenxin;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class LyricsView extends ScrollView {

    private static final int WORD_HIGHLIGHT_COLOR = Color.parseColor("#FFFFFF");

    private final LinearLayout container;
    private final List<LineState> lineStates = new ArrayList<>();
    private List<LyricLine> lyricLines = new ArrayList<>();
    private int currentIndex = -1;
    private int currentWordIndex = -1;
    private int normalColor = Color.parseColor("#A8A4BA");
    private int currentColor = Color.parseColor("#61E8FF");

    public LyricsView(Context context) {
        this(context, null);
    }

    public LyricsView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LyricsView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setFadingEdgeLength(0);
        setClipToPadding(false);
        setLongClickable(true);
        setOnLongClickListener(v -> {
            copyAllLyrics();
            return true;
        });
        container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(8), dp(12), dp(8), dp(12));
        addView(container, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    public void setLyrics(List<LyricLine> lines) {
        lyricLines = lines == null ? new ArrayList<>() : new ArrayList<>(lines);
        currentIndex = -1;
        currentWordIndex = -1;
        container.removeAllViews();
        lineStates.clear();
        if (lyricLines.isEmpty()) {
            TextView emptyView = createLineView("暂无歌词");
            emptyView.setTextColor(Color.parseColor("#6F7694"));
            container.addView(emptyView);
            lineStates.add(new LineState(emptyView, null));
            return;
        }
        for (LyricLine line : lyricLines) {
            TextView textView = createLineView(line.getText());
            container.addView(textView);
            lineStates.add(new LineState(textView, line));
        }
        refreshHighlight(0, 0);
    }

    public void setCurrentPosition(long positionMs) {
        if (lyricLines.isEmpty()) {
            return;
        }
        int index = LyricsSynchronizer.findCurrentIndex(lyricLines, positionMs);
        int wordIndex = -1;
        if (index >= 0 && index < lyricLines.size()) {
            List<LyricLine.LyricWord> words = lyricLines.get(index).getWords();
            if (words != null && !words.isEmpty()) {
                wordIndex = LyricsSynchronizer.findCurrentWordIndex(words, positionMs);
            }
        }
        refreshHighlight(index, wordIndex);
    }

    public void highlightIndex(int index) {
        refreshHighlight(index, -1);
    }

    private void refreshHighlight(int index, int wordIndex) {
        if (lineStates.isEmpty()) {
            return;
        }
        int safeIndex = Math.max(-1, Math.min(index, lineStates.size() - 1));
        if (safeIndex == currentIndex && wordIndex == currentWordIndex) {
            return;
        }
        currentIndex = safeIndex;
        currentWordIndex = wordIndex;
        for (int i = 0; i < lineStates.size(); i++) {
            LineState state = lineStates.get(i);
            boolean current = i == currentIndex;
            if (state.line == null) {
                state.textView.setTextColor(Color.parseColor("#6F7694"));
                state.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                state.textView.setTypeface(state.textView.getTypeface(), Typeface.NORMAL);
                state.textView.setAlpha(1f);
                continue;
            }
            if (current && state.line.hasWordTiming()) {
                state.textView.setText(buildWordSpannable(state.line, currentWordIndex));
            } else {
                state.textView.setText(state.line.getText());
            }
            state.textView.setTextColor(current ? currentColor : normalColor);
            state.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, current ? 18 : 14);
            state.textView.setTypeface(state.textView.getTypeface(), current ? Typeface.BOLD : Typeface.NORMAL);
            state.textView.setAlpha(current ? 1f : 0.72f);
        }
        if (currentIndex >= 0) {
            post(this::scrollCurrentIntoView);
        }
    }

    private CharSequence buildWordSpannable(LyricLine line, int activeWordIndex) {
        List<LyricLine.LyricWord> words = line.getWords();
        if (words == null || words.isEmpty()) {
            return line.getText();
        }
        StringBuilder builder = new StringBuilder();
        List<int[]> ranges = new ArrayList<>();
        for (LyricLine.LyricWord word : words) {
            if (word == null) {
                continue;
            }
            int start = builder.length();
            String text = word.getText() == null ? "" : word.getText();
            builder.append(text);
            ranges.add(new int[]{start, builder.length()});
        }
        SpannableStringBuilder spannable = new SpannableStringBuilder(builder.toString());
        for (int i = 0; i < ranges.size(); i++) {
            int[] range = ranges.get(i);
            boolean active = i == activeWordIndex;
            spannable.setSpan(new ForegroundColorSpan(active ? WORD_HIGHLIGHT_COLOR : normalColor), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(new StyleSpan(active ? Typeface.BOLD : Typeface.NORMAL), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return spannable;
    }

    private void scrollCurrentIntoView() {
        if (currentIndex < 0 || currentIndex >= lineStates.size()) {
            return;
        }
        View target = lineStates.get(currentIndex).textView;
        int targetTop = target.getTop();
        int centerOffset = getHeight() / 2 - target.getHeight() / 2;
        smoothScrollTo(0, Math.max(0, targetTop - centerOffset));
    }

    private TextView createLineView(String text) {
        TextView textView = new TextView(getContext());
        textView.setLayoutParams(new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        textView.setPadding(dp(4), dp(7), dp(4), dp(7));
        textView.setTextColor(normalColor);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        textView.setGravity(Gravity.CENTER);
        textView.setTextIsSelectable(true);
        textView.setSingleLine(false);
        textView.setLineSpacing(dp(4), 1f);
        textView.setText(text == null || text.trim().isEmpty() ? "..." : text.trim());
        return textView;
    }

    private void copyAllLyrics() {
        if (lyricLines.isEmpty()) {
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (LyricLine line : lyricLines) {
            if (line != null && line.getText() != null && !line.getText().trim().isEmpty()) {
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(line.getText().trim());
            }
        }
        if (builder.length() == 0) {
            return;
        }
        ClipboardManager clipboardManager = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("歌词", builder.toString()));
            Toast.makeText(getContext(), "歌词已复制", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private static final class LineState {
        private final TextView textView;
        private final LyricLine line;

        private LineState(TextView textView, LyricLine line) {
            this.textView = textView;
            this.line = line;
        }
    }
}
