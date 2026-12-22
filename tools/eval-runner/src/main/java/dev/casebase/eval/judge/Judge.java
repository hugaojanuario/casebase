package dev.casebase.eval.judge;

import dev.casebase.eval.triage.SourceCase;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.EntityParamSpec;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Lazy
@Component
public class Judge {

    private static final int MAX_CHARS = 3000;

    private final ChatClient chat;

    public Judge(ChatModel chatModel) {
        this.chat = ChatClient.create(chatModel);
    }

    public Verdict score(SourceCase c, String probableCause) {
        Verdict verdict = chat.prompt()
            .user(u -> u.text(new ClassPathResource("prompts/judge-v1.st")).param("ticket", c.title() + "\n" + limit(c.symptom()))
                .param("solution", limit(c.solution())).param("answer", probableCause))
            .call().entity(Verdict.class, EntityParamSpec::useProviderStructuredOutput);
        return new Verdict(verdict.reason(), Math.clamp(verdict.score(), 1, 5));
    }

    private static String limit(String text) {
        return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
    }
}
