package com.example.wenxin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ToolsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tools, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTool(view, R.id.toolHotImage, "魔法图片");
        bindTool(view, R.id.toolHotVideo, "魔法视频");
        bindTool(view, R.id.toolTeacher, "解题老师");
        bindTool(view, R.id.toolStory, "故事大王");
        bindTool(view, R.id.toolWriteOffice, "放心写");
        bindTool(view, R.id.toolPpt, "AI PPT");
        bindTool(view, R.id.toolTranslateOffice, "翻译");
        bindTool(view, R.id.toolImageCreative, "魔法图片");
        bindTool(view, R.id.toolVideoCreative, "魔法视频");
    }

    private void bindTool(View root, int viewId, String toolName) {
        View target = root.findViewById(viewId);
        if (target == null) {
            return;
        }
        target.setOnClickListener(v -> openNewChatWithPrompt(ToolPrompts.forTool(toolName)));
    }

    private void openNewChatWithPrompt(String prompt) {
        Intent intent = new Intent(requireContext(), MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_PREFILL_PROMPT, prompt);
        startActivity(intent);
    }
}
