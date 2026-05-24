package com.example.wenxin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GenerateActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SongHistoryRepository historyRepository;
    private FirebaseSongRepository firebaseSongRepository;
    private EditText etDescription;
    private TextView tvCount;
    private TextView btnStart;
    private View loadingView;
    private TextView tvResult;
    private String selectedStyle = "流行";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_generate);

        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.BLACK);

        etDescription = findViewById(R.id.etMusicDescription);
        tvCount = findViewById(R.id.tvMusicCount);
        btnStart = findViewById(R.id.btnStartGenerate);
        loadingView = findViewById(R.id.generateLoading);
        tvResult = findViewById(R.id.tvGenerateResult);
        historyRepository = new SongHistoryRepository(this);
        firebaseSongRepository = new FirebaseSongRepository(this);

        View root = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            insets.getInsets(WindowInsetsCompat.Type.systemBars());
            return insets;
        });

        findViewById(R.id.btnGenerateBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnHistorySongs).setOnClickListener(v -> startActivity(new Intent(this, SongHistoryActivity.class)));
        bindStyle(R.id.chipPop, "流行");
        bindStyle(R.id.chipRnB, "R&B");
        bindStyle(R.id.chipAncient, "古风");
        bindStyle(R.id.chipRap, "说唱");
        bindStyle(R.id.chipElectronic, "电子");
        bindStyle(R.id.chipFolk, "民谣");

        etDescription.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvCount.setText(s.length() + "/200");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnStart.setOnClickListener(v -> startGenerate());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (GenerateLifecycleLogic.shouldShutdownExecutorOnDestroy(isChangingConfigurations())) {
            executor.shutdownNow();
        }
    }

    private void bindStyle(int viewId, String style) {
        TextView chip = findViewById(viewId);
        chip.setOnClickListener(v -> {
            selectedStyle = style;
            resetChip(R.id.chipPop);
            resetChip(R.id.chipRnB);
            resetChip(R.id.chipAncient);
            resetChip(R.id.chipRap);
            resetChip(R.id.chipElectronic);
            resetChip(R.id.chipFolk);
            chip.setBackgroundResource(R.drawable.bg_generate_chip_selected);
        });
    }

    private void resetChip(int viewId) {
        findViewById(viewId).setBackgroundResource(R.drawable.bg_generate_chip);
    }

    private void startGenerate() {
        String description = etDescription.getText().toString();
        if (!MusicGenerationLogic.isValidDescription(description)) {
            Toast.makeText(this, "请至少输入 4 个字的歌曲描述", Toast.LENGTH_SHORT).show();
            return;
        }
        setGenerating(true);
        tvResult.setVisibility(View.VISIBLE);
        tvResult.setText("正在生成歌词并创作完整音频，请稍候...");
        executor.execute(() -> {
            try {
                Song song = MusicGenerationRepository.createDefault().generateSong(description, selectedStyle);
                historyRepository.saveSong(song);
                firebaseSongRepository.saveSongMetadata(song);
                runOnUiThread(() -> openMusicPlayer(song));
            } catch (Exception exception) {
                runOnUiThread(() -> {
                    setGenerating(false);
                    tvResult.setText("生成失败：" + exception.getMessage());
                    Toast.makeText(this, "生成失败，请稍后重试", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void openMusicPlayer(Song song) {
        setGenerating(false);
        MusicPlayerActivity.start(this, song);
    }

    private void setGenerating(boolean generating) {
        loadingView.setVisibility(generating ? View.VISIBLE : View.GONE);
        btnStart.setEnabled(!generating);
        etDescription.setEnabled(!generating);
        btnStart.setAlpha(generating ? 0.65f : 1f);
    }
}
