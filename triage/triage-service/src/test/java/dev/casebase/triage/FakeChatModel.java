package dev.casebase.triage;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

public class FakeChatModel implements ChatModel {

    private final AtomicInteger calls = new AtomicInteger();
    private volatile String answer;
    private volatile Prompt last;

    /** Null makes every call fail. */
    public void answer(String answer) {
        this.answer = answer;
        calls.set(0);
    }

    public int calls() {
        return calls.get();
    }

    public String lastPrompt() {
        return last.getContents();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        calls.incrementAndGet();
        last = prompt;
        if (answer == null) {
            throw new IllegalStateException("model is down");
        }
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))),
            ChatResponseMetadata.builder().usage(new DefaultUsage(1000, 100)).build());
    }
}
