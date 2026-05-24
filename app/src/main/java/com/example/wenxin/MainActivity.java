package com.example.wenxin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_PREFILL_PROMPT = "extra_prefill_prompt";

    private EditText etMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main);
        View topBar = findViewById(R.id.topBar);
        View inputContainer = findViewById(R.id.inputContainer);
        etMessage = findViewById(R.id.etMessage);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            boolean keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());

            topBar.setPadding(
                    topBar.getPaddingLeft(),
                    systemBars.top,
                    topBar.getPaddingRight(),
                    topBar.getPaddingBottom()
            );

            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) inputContainer.getLayoutParams();
            params.bottomMargin = keyboardVisible ? ime.bottom + 8 : systemBars.bottom + 8;
            inputContainer.setLayoutParams(params);

            inputContainer.setPadding(
                    inputContainer.getPaddingLeft(),
                    inputContainer.getPaddingTop(),
                    inputContainer.getPaddingRight(),
                    inputContainer.getPaddingBottom()
            );
            return insets;
        });

        bindTopicClick(R.id.topicJob);
        bindTopicClick(R.id.topicSecurity);
        bindTopicClick(R.id.topicCoffee);
        bindTopicClick(R.id.topicPillow);
        bindTopicClick(R.id.topicWater);
        bindTopicClick(R.id.topicSleep);
        bindTopicClick(R.id.topicExercise);
        bindTopicClick(R.id.topicReading);
        bindTopicClick(R.id.topicStress);

        bindToolClick(R.id.toolWrite, ToolPrompts.forTool("放心写"));
        bindToolClick(R.id.toolMagic, ToolPrompts.forTool("魔法图片"));
        bindToolClick(R.id.toolTeacher, ToolPrompts.forTool("解题老师"));
        bindToolClick(R.id.toolTranslate, ToolPrompts.forTool("翻译"));
        bindToolClick(R.id.toolSummary, "请帮我总结以下内容的核心要点：");
        bindToolClick(R.id.toolCode, "请帮我写一段代码，功能是：");
        bindToolClick(R.id.toolEmail, "请帮我写一封专业的邮件，内容是：");

        findViewById(R.id.btnBack).setOnClickListener(v -> openConversationHub());
        findViewById(R.id.btnMute).setOnClickListener(v -> showToast("已切换静音模式"));
        findViewById(R.id.btnMenu).setOnClickListener(v -> showToast("更多功能即将上线"));
        findViewById(R.id.btnVoice).setOnClickListener(v -> showToast("语音输入功能开发中"));
        findViewById(R.id.btnCamera).setOnClickListener(v -> showToast("拍照识别功能开发中"));
        findViewById(R.id.btnAdd).setOnClickListener(v -> showToast("更多操作功能开发中"));
        findViewById(R.id.btnSend).setOnClickListener(v -> sendMessage());

        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            boolean isSendAction = actionId == EditorInfo.IME_ACTION_SEND;
            boolean isEnterKey = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (isSendAction || isEnterKey) {
                sendMessage();
                return true;
            }
            return false;
        });

        String prefillPrompt = getIntent().getStringExtra(EXTRA_PREFILL_PROMPT);
        if (!TextUtils.isEmpty(prefillPrompt)) {
            fillInput(prefillPrompt, false);
        }
    }

    @Override
    public void onBackPressed() {
        openConversationHub();
    }

    private void bindTopicClick(int viewId) {
        TextView topicView = findViewById(viewId);
        topicView.setOnClickListener(v -> fillInput(extractTopicText(topicView.getText().toString()), true));
    }

    private void bindToolClick(int viewId, String prompt) {
        findViewById(viewId).setOnClickListener(v -> fillInput(prompt, false));
    }

    private void fillInput(String content, boolean showToast) {
        etMessage.requestFocus();
        etMessage.setText(content);
        etMessage.setSelection(etMessage.getText().length());
        if (showToast) {
            showToast("已为你填入问题");
        }
    }

    private String extractTopicText(String text) {
        return text.replace("→", "").trim();
    }

    private void sendMessage() {
        String message = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(message)) {
            showToast("先输入点内容吧");
            return;
        }

        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_INITIAL_MESSAGE, message);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        etMessage.setText("");
    }

    private void openConversationHub() {
        Intent intent = new Intent(this, MainContainerActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
