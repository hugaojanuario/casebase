package dev.casebase.triage.messaging;

import dev.casebase.events.EventCodec;
import dev.casebase.events.TicketOpened;
import dev.casebase.triage.domain.triage.service.TriageService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TicketConsumer {

    private final EventCodec codec;
    private final TriageService triages;
    private final TicketPublisher publisher;

    public TicketConsumer(EventCodec codec, TriageService triages, TicketPublisher publisher) {
        this.codec = codec;
        this.triages = triages;
        this.publisher = publisher;
    }

    /**
     * The offset moves only after ticket.triaged is confirmed. A crash before that repeats the event: the triage is
     * reused and only the announcement is sent again.
     */
    @KafkaListener(id = "ticket-triager", topics = "casebase.ticket.opened.v1",
        properties = {"max.poll.records=1", "max.poll.interval.ms=900000"})
    void onTicketOpened(String message) {
        TicketOpened opened = codec.read(message, TicketOpened.class).payload();
        triages.triageOnce(opened.ticketId());
        publisher.triaged(opened.ticketId());
    }
}
