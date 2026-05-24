package com.example.wenxin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {

    private EditText etMessage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etMessage = view.findViewById(R.id.etMessage);

        bindTopicClick(view, R.id.topicJob);
        bindTopicClick(view, R.id.topicSecurity);
        bindTopicClick(view, R.id.topicCoffee);
        bindTopicClick(view, R.id.topicPillow);
        bindTopicClick(view, R.id.topicWater);
        bindTopicClick(view, R.id.topicSleep);
        bindTopicClick(view, R.id.topicExercise);
        bindTopicClick(view, R.id.topicReading);
        bindTopicClick(view, R.id.topicStress);

        bindToolClick(view, R.id.toolWrite, "请帮我写一篇结构清晰、表达自然的内容。");
        bindToolClick(view, R.id.toolMagic, "请帮我进行一次更有创意的内容创作。\n主题是：");
        bindToolClick(view, R.id.toolTeacher, "请像老师一样一步一步帮我讲解这道题：");
        bindToolClick(view, R.id.toolTranslate, "请帮我把下面这段内容翻译成英文：");
        bindToolClick(view, R.id.toolSummary, "请帮我总结以下内容的核心要点：");
        bindToolClick(view, R.id.toolCode, "请帮我写一段代码，功能是：");
        bindToolClick(view, R.id.toolEmail, "请帮我写一封专业的邮件，内容是：");

        view.findViewById(R.id.btnBack).setOnClickListener(v -> requireActivity().finish());
        view.findViewById(R.id.btnMute).setOnClickListener(v -> showToast("已切换静音模式"));
        view.findViewById(R.id.btnMenu).setOnClickListener(v -> showToast("更多功能即将上线"));
        view.findViewById(R.id.btnVoice).setOnClickListener(v -> showToast("语音输入功能开发中"));
        view.findViewById(R.id.btnCamera).setOnClickListener(v -> showToast("拍照识别功能开发中"));
        view.findViewById(R.id.btnAdd).setOnClickListener(v -> showToast("更多操作功能开发中"));
        view.findViewById(R.id.btnSend).setOnClickListener(v -> sendMessage());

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
    }

    private void bindTopicClick(View root, int viewId) {
        TextView topicView = root.findViewById(viewId);
        topicView.setOnClickListener(v -> fillInput(extractTopicText(topicView.getText().toString()), true));
    }

    private void bindToolClick(View root, int viewId, String prompt) {
        root.findViewById(viewId).setOnClickListener(v -> fillInput(prompt, false));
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

        Intent intent = new Intent(requireContext(), ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_INITIAL_MESSAGE, message);
        startActivity(intent);
        requireActivity().overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        etMessage.setText("");
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}
