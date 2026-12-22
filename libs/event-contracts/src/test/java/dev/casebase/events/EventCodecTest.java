package dev.casebase.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class EventCodecTest {

    final EventCodec codec = new EventCodec(JsonMapper.builder().build());

    @Test
    void writesAndReadsTheSameEvent() {
        EventEnvelope<CaseRegistered> event = EventEnvelope.of(new CaseRegistered(UUID.randomUUID()));
        assertThat(codec.write(event)).contains("\"type\":\"case.registered\"", "\"version\":1", "\"occurredAt\":\"20");
        assertThat(codec.read(codec.write(event), CaseRegistered.class)).isEqualTo(event);
    }

    @Test
    void namesTopicsAfterTypeAndVersion() {
        assertThat(EventType.CASE_REGISTERED.topic()).isEqualTo("casebase.case.registered.v1");
        assertThat(EventType.TICKET_OPENED.dlq()).isEqualTo("casebase.ticket.opened.v1.dlq");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "not json", "null", "{}",
        "{\"eventId\":\"0b0e4f43-7f3f-4b4e-9b1c-0e3f8b9d6a11\",\"type\":\"repo.updated\",\"version\":1,\"payload\":{}}",
        "{\"eventId\":\"0b0e4f43-7f3f-4b4e-9b1c-0e3f8b9d6a11\",\"type\":\"case.registered\",\"version\":2,\"payload\":{}}",
    })
    void rejectsWhatItCannotUnderstand(String message) {
        assertThatThrownBy(() -> codec.read(message, CaseRegistered.class)).isInstanceOf(IllegalArgumentException.class);
    }
}
