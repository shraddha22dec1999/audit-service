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

    private final AuditService service;
    private final ObjectMapper json;

    AuditEventListener(AuditService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @KafkaListener(topics = Topics.AUDIT)
    void on(String payload) throws JsonProcessingException {
        AuditEvent e = json.readValue(payload, AuditEvent.class);
        if (blank(e.actor()) || blank(e.action()) || blank(e.message())) {
            log.warn("Dropping audit event {} without actor, action or message", e.eventId());
            return;
        }
        if (service.append(e.eventId(), e.actor(), e.action(), e.requestId(), e.message()) == null) {
            log.debug("Audit event {} already written", e.eventId());
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
