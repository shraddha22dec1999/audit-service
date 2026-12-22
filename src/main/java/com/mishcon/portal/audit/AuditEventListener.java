package com.mishcon.portal.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mishcon.portal.common.events.AuditEvent;
import com.mishcon.portal.common.events.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Writes every {@link AuditEvent} from Kafka to the hash-chained log. One consumer thread, so
 * entries are appended one at a time. Failures are retried, then parked on portal.audit.DLT.
 */
@Component
class AuditEventListener {
    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditService audit;
    private final ObjectMapper json;

    AuditEventListener(AuditService audit, ObjectMapper json) {
        this.audit = audit;
        this.json = json;
    }

    @KafkaListener(topics = Topics.AUDIT)
    void on(String payload) throws JsonProcessingException {
        AuditEvent event = json.readValue(payload, AuditEvent.class);
        if (event.eventId() == null || event.eventId().isBlank() || event.occurredAt() == null
                || blank(event.actor()) || blank(event.action()) || blank(event.message())) {
            log.warn("Dropping audit event {} with incomplete fields", event.eventId());
            return;
        }
        audit.append(event);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
