package com.example.wenxin;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.wenxin.data.AppDatabase;
import com.example.wenxin.data.ConversationDao;
import com.example.wenxin.data.ConversationEntity;
import com.example.wenxin.data.MessageDao;
import com.example.wenxin.data.MessageEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_MESSAGE = "extra_initial_message";
    public static final String EXTRA_CONVERSATION_ID = "extra_conversation_id";
    private static final String STATE_MESSAGES = "state_messages";
    private static final String STATE_CONVERSATION_ID = "state_conversation_id";

    private static final String WAITING_TEXT = "文心正在思考";
    private static final String GREETING_MESSAGE = "你好，我是文心。很高兴继续这段对话。";

    private final List<ChatMessage> messages = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler waitingHandler = new Handler(Looper.getMainLooper());
    private final Runnable waitingRunnable = new Runnable() {
        @Override
        public void run() {
            if (!generating || currentStreamedContent == null || currentStreamedContent.length() > 0 || currentAssistantPosition < 0) {
                return;
            }
            waitingDotCount = (waitingDotCount + 1) % 4;
            adapter.updateMessage(currentAssistantPosition, WAITING_TEXT + repeatDots(waitingDotCount));
            waitingHandler.postDelayed(this, 450L);
        }
    };
    private ChatAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etChatInput;
    private ImageButton btnChatSend;
    private TextView tvGeneratingStatus;
    private StreamCancellationToken currentStreamToken;
    private String currentUserContent;
    private StringBuilder currentStreamedContent;
    private int currentAssistantPosition = -1;
    private int waitingDotCount;
    private boolean generating;
    private MessageDao messageDao;
    private ConversationDao conversationDao;
    private long currentConversationId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);

        messageDao = AppDatabase.getInstance(this).messageDao();
        conversationDao = AppDatabase.getInstance(this).conversationDao();
        currentConversationId = savedInstanceState != null
                ? savedInstanceState.getLong(STATE_CONVERSATION_ID, -1)
                : getIntent().getLongExtra(EXTRA_CONVERSATION_ID, -1);

        View root = findViewById(R.id.chatRoot);
        View topBar = findViewById(R.id.chatTopBar);
        View inputBar = findViewById(R.id.chatInputBar);
        rvMessages = findViewById(R.id.rvMessages);
        etChatInput = findViewById(R.id.etChatInput);
        btnChatSend = findViewById(R.id.btnChatSend);
        tvGeneratingStatus = findViewById(R.id.tvGeneratingStatus);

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

            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) inputBar.getLayoutParams();
            params.bottomMargin = keyboardVisible ? ime.bottom + 8 : systemBars.bottom + 8;
            inputBar.setLayoutParams(params);

            return insets;
        });

        setupList();
        setupActions();
        setGenerating(false);
        restoreConversation(savedInstanceState);
    }

    @Override
    protected void onDestroy() {
        if (currentStreamToken != null) {
            currentStreamToken.cancel();
        }
        waitingHandler.removeCallbacks(waitingRunnable);
        super.onDestroy();
        executor.shutdown();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(STATE_MESSAGES, new ArrayList<>(messages));
        outState.putLong(STATE_CONVERSATION_ID, currentConversationId);
    }

    @Override
    public void onBackPressed() {
        openConversationHub();
    }

    private void setupList() {
        adapter = new ChatAdapter(messages);
        adapter.setOnMessageLongClickListener(this::confirmDeleteMessage);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);
    }

    private void setupActions() {
        findViewById(R.id.btnChatBack).setOnClickListener(v -> openConversationHub());
        findViewById(R.id.btnChatMore).setOnClickListener(v -> showToast("更多功能即将上线"));
        findViewById(R.id.btnChatAdd).setOnClickListener(v -> showToast("附件功能开发中"));
        bindToolClick(R.id.toolWrite, ToolPrompts.forTool("放心写"));
        bindToolClick(R.id.toolMagic, ToolPrompts.forTool("魔法图片"));
        bindToolClick(R.id.toolTeacher, ToolPrompts.forTool("解题老师"));
        bindToolClick(R.id.toolTranslate, ToolPrompts.forTool("翻译"));
        bindToolClick(R.id.toolSummary, "请帮我总结以下内容的核心要点：");
        bindToolClick(R.id.toolCode, "请帮我写一段代码，功能是：");
        bindToolClick(R.id.toolEmail, "请帮我写一封专业的邮件，内容是：");
        btnChatSend.setOnClickListener(v -> {
            if (generating) {
                stopGenerating();
            } else {
                sendCurrentMessage();
            }
        });

        etChatInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean isSendAction = actionId == EditorInfo.IME_ACTION_SEND;
            boolean isEnterKey = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (isSendAction || isEnterKey) {
                if (!generating) {
                    sendCurrentMessage();
                }
                return true;
            }
            return false;
        });
    }

    @SuppressWarnings("unchecked")
    private void restoreConversation(Bundle savedInstanceState) {
        messages.clear();

        if (savedInstanceState != null) {
            Object savedMessages = savedInstanceState.getSerializable(STATE_MESSAGES);
            if (savedMessages instanceof ArrayList<?>) {
                messages.addAll((ArrayList<ChatMessage>) savedMessages);
                adapter.notifyDataSetChanged();
                scrollToBottom();
                return;
            }
        }

        String initialMessage = getIntent().getStringExtra(EXTRA_INITIAL_MESSAGE);
        if (currentConversationId == -1) {
            messages.add(new ChatMessage(GREETING_MESSAGE, false));
            adapter.notifyDataSetChanged();
            if (!TextUtils.isEmpty(initialMessage)) {
                appendUserAndReply(initialMessage);
            }
            scrollToBottom();
            return;
        }

        executor.execute(() -> {
            List<MessageEntity> entities = messageDao.getMessagesByConversationId(currentConversationId);
            runOnUiThread(() -> {
                messages.clear();
                messages.add(new ChatMessage(GREETING_MESSAGE, false));
                for (MessageEntity entity : entities) {
                    messages.add(new ChatMessage(entity.getContent(), entity.isUser()));
                }
                if (!TextUtils.isEmpty(initialMessage)) {
                    appendUserAndReply(initialMessage);
                }
                adapter.notifyDataSetChanged();
                scrollToBottom();
            });
        });
    }

    private void bindToolClick(int viewId, String prompt) {
        View target = findViewById(viewId);
        if (target != null) {
            target.setOnClickListener(v -> fillInput(prompt));
        }
    }

    private void fillInput(String content) {
        if (TextUtils.isEmpty(content)) {
            return;
        }
        etChatInput.requestFocus();
        etChatInput.setText(content);
        etChatInput.setSelection(etChatInput.getText().length());
    }

    private void sendCurrentMessage() {
        String content = etChatInput.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            showToast("先输入点内容吧");
            return;
        }

        if (generating) {
            showToast("文心正在生成中，可先停止当前回复");
            return;
        }

        appendUserAndReply(content);
        etChatInput.setText("");
    }

    private void appendUserAndReply(String content) {
        ChatMessage userMessage = new ChatMessage(content, true);
        ChatMessage assistantMessage = new ChatMessage(WAITING_TEXT, false);
        List<ChatMessage> contextMessages = buildContextMessages(content);

        adapter.addMessage(userMessage);
        adapter.addMessage(assistantMessage);
        currentAssistantPosition = adapter.getItemCount() - 1;
        currentUserContent = content;
        currentStreamedContent = new StringBuilder();
        currentStreamToken = new StreamCancellationToken();
        setGenerating(true);
        startWaitingAnimation();
        scrollToBottom();

        executor.execute(() -> {
            AiClient client = createAiClient();
            StreamCancellationToken token = currentStreamToken;
            if (client instanceof RealAiClient) {
                ((RealAiClient) client).streamReply(contextMessages, token, createStreamCallback(content, token));
            } else {
                client.streamReply(content, token, createStreamCallback(content, token));
            }
        });
    }

    private AiClient createAiClient() {
        if (TextUtils.isEmpty(BuildConfig.LLM_BASE_URL) || TextUtils.isEmpty(BuildConfig.LLM_API_KEY)) {
            return new MockAiClient();
        }
        return new RealAiClient(BuildConfig.LLM_BASE_URL, BuildConfig.LLM_API_KEY);
    }

    private void streamFallbackReply(String content, StreamCancellationToken token) {
        currentStreamedContent.setLength(0);
        runOnUiThread(() -> adapter.updateMessage(currentAssistantPosition, WAITING_TEXT));
        new MockAiClient().streamReply(content, token, createStreamCallback(content, token, false));
    }

    private AiClient.StreamCallback createStreamCallback(String content, StreamCancellationToken token) {
        return createStreamCallback(content, token, true);
    }

    private AiClient.StreamCallback createStreamCallback(String content, StreamCancellationToken token, boolean allowFallback) {
        return new AiClient.StreamCallback() {
            @Override
            public void onChunk(String chunk) {
                currentStreamedContent.append(chunk);
                runOnUiThread(() -> {
                    stopWaitingAnimation();
                    adapter.updateMessage(currentAssistantPosition, currentStreamedContent.toString());
                    scrollToBottom();
                });
            }

            @Override
            public void onComplete(String fullContent) {
                persistExchange(content, fullContent);
                runOnUiThread(() -> setGenerating(false));
            }

            @Override
            public void onError(Throwable throwable) {
                if (allowFallback) {
                    streamFallbackReply(content, token);
                    return;
                }
                String fallback = "抱歉，生成回复时遇到问题，请稍后重试。";
                runOnUiThread(() -> {
                    adapter.updateMessage(currentAssistantPosition, fallback);
                    setGenerating(false);
                });
                persistExchange(content, fallback);
            }
        };
    }

    private List<ChatMessage> buildContextMessages(String currentContent) {
        List<ChatMessage> context = new ArrayList<>();
        for (ChatMessage message : messages) {
            if (message == null || TextUtils.isEmpty(message.getContent())) {
                continue;
            }
            String text = message.getContent().trim();
            if (GREETING_MESSAGE.equals(text) || text.startsWith(WAITING_TEXT)) {
                continue;
            }
            context.add(new ChatMessage(text, message.isUser()));
        }
        if (context.isEmpty() || !context.get(context.size() - 1).isUser() || !currentContent.equals(context.get(context.size() - 1).getContent())) {
            context.add(new ChatMessage(currentContent, true));
        }
        return context;
    }

    private void startWaitingAnimation() {
        waitingDotCount = 0;
        adapter.updateMessage(currentAssistantPosition, WAITING_TEXT);
        waitingHandler.removeCallbacks(waitingRunnable);
        waitingHandler.postDelayed(waitingRunnable, 450L);
    }

    private void stopWaitingAnimation() {
        waitingHandler.removeCallbacks(waitingRunnable);
    }

    private String repeatDots(int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append('。');
        }
        return builder.toString();
    }

    private void stopGenerating() {
        if (currentStreamToken != null) {
            currentStreamToken.cancel();
        }
        String partialContent = currentStreamedContent == null ? "" : currentStreamedContent.toString();
        if (TextUtils.isEmpty(partialContent)) {
            partialContent = "已停止生成。";
            if (currentAssistantPosition >= 0) {
                adapter.updateMessage(currentAssistantPosition, partialContent);
            }
        }
        String finalContent = partialContent + "\n\n（已停止生成）";
        if (currentAssistantPosition >= 0) {
            adapter.updateMessage(currentAssistantPosition, finalContent);
        }
        if (!TextUtils.isEmpty(currentUserContent)) {
            String userContent = currentUserContent;
            String assistantContent = finalContent;
            executor.execute(() -> persistExchange(userContent, assistantContent));
        }
        setGenerating(false);
    }

    private void setGenerating(boolean value) {
        generating = value;
        tvGeneratingStatus.setVisibility(value ? View.VISIBLE : View.GONE);
        btnChatSend.setImageResource(value ? R.drawable.ic_input_stop : R.drawable.ic_input_send);
        btnChatSend.setContentDescription(value ? "停止生成" : getString(R.string.action_send));
        etChatInput.setEnabled(!value);
        if (!value) {
            stopWaitingAnimation();
            currentStreamToken = null;
            currentUserContent = null;
            currentStreamedContent = null;
            currentAssistantPosition = -1;
        }
    }

    private void persistExchange(String userContent, String assistantContent) {
        long timestamp = System.currentTimeMillis();

        if (currentConversationId == -1) {
            String title = ChatLogic.titleFromMessage(userContent);
            ConversationEntity conversation = new ConversationEntity(title, assistantContent, timestamp + 1, 0);
            currentConversationId = conversationDao.insert(conversation);
        }

        messageDao.insert(new MessageEntity(currentConversationId, userContent, true, timestamp));
        messageDao.insert(new MessageEntity(currentConversationId, assistantContent, false, timestamp + 1));

        ConversationEntity conversation = conversationDao.getConversationById(currentConversationId);
        if (conversation != null) {
            conversation.setLastMessage(assistantContent);
            conversation.setLastMessageTime(timestamp + 1);
            conversation.setMessageCount(ChatLogic.nextMessageCount(conversation.getMessageCount()));
            conversationDao.update(conversation);
        }
    }

    private void confirmDeleteMessage(int position, ChatMessage message) {
        if (generating) {
            showToast("生成中暂不能删除消息");
            return;
        }
        if (message == null || GREETING_MESSAGE.equals(message.getContent())) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("删除消息")
                .setMessage("确定删除这条对话内容吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (DialogInterface dialog, int which) -> deleteMessageAt(position))
                .show();
    }

    private void deleteMessageAt(int position) {
        if (position < 0 || position >= messages.size()) {
            return;
        }
        adapter.removeMessage(position);
        if (currentAssistantPosition >= position) {
            currentAssistantPosition--;
        }
        executor.execute(this::rewritePersistedMessages);
    }

    private void rewritePersistedMessages() {
        if (currentConversationId == -1) {
            return;
        }
        messageDao.deleteByConversationId(currentConversationId);
        long timestamp = System.currentTimeMillis();
        int savedCount = 0;
        String lastMessage = "";
        for (ChatMessage message : new ArrayList<>(messages)) {
            if (message == null || TextUtils.isEmpty(message.getContent()) || GREETING_MESSAGE.equals(message.getContent())) {
                continue;
            }
            String content = message.getContent().trim();
            messageDao.insert(new MessageEntity(currentConversationId, content, message.isUser(), timestamp + savedCount));
            lastMessage = content;
            savedCount++;
        }
        ConversationEntity conversation = conversationDao.getConversationById(currentConversationId);
        if (conversation != null) {
            conversation.setLastMessage(TextUtils.isEmpty(lastMessage) ? "暂无消息" : lastMessage);
            conversation.setLastMessageTime(timestamp);
            conversation.setMessageCount(savedCount);
            conversationDao.update(conversation);
        }
    }

    private void openConversationHub() {
        Intent intent = new Intent(this, MainContainerActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void scrollToBottom() {
        if (adapter.getItemCount() > 0) {
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        }
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
