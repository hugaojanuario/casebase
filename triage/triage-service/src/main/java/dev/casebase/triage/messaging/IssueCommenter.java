package dev.casebase.triage.messaging;

import dev.casebase.events.EventCodec;
import dev.casebase.events.TicketTriaged;
import dev.casebase.triage.domain.triage.service.IssueCommentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class IssueCommenter {

    private final EventCodec codec;
    private final IssueCommentService comments;

    public IssueCommenter(EventCodec codec, IssueCommentService comments) {
        this.codec = codec;
        this.comments = comments;
    }

    @KafkaListener(id = "issue-commenter", topics = "casebase.ticket.triaged.v1")
    void onTicketTriaged(String message) {
        comments.comment(codec.read(message, TicketTriaged.class).payload().ticketId());
    }
}
