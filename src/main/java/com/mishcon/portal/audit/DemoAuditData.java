package com.mishcon.portal.audit;

import com.mishcon.portal.common.events.AuditEvent;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "portal.demo-data", name = "enabled", havingValue = "true")
class DemoAuditData implements CommandLineRunner {
    private final AuditRepository repo;
    private final AuditService audit;

    DemoAuditData(AuditRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            return;
        }

        Instant start = Instant.now().minus(7, ChronoUnit.DAYS);
        List<AuditEvent> events = List.of(
                event("REQ-1001", 0, 0, start, "shraddha", "request.created", "Requested repository write access."),
                event("REQ-1001", 1, 0, start, "manpreet", "request.approved", "L1 approved the request."),
                event("REQ-1001", 2, 0, start, "amit", "request.rejected", "L2 rejected the request."),
                event("REQ-1001", 3, 0, start, "amit", "request.status_changed", "Request status changed from PENDING_APPROVAL to REJECTED."),
                event("REQ-1002", 0, 2, start, "shraddha", "request.created", "Requested a product build workflow."),
                event("REQ-1002", 1, 2, start, "manpreet", "request.approved", "L1 approved the request."),
                event("REQ-1002", 2, 2, start, "amit", "request.approved", "L2 approved the request."),
                event("REQ-1002", 3, 2, start, "system", "request.status_changed", "Request status changed from PROVISIONING to ACTIVE."),
                event("REQ-1003", 0, 4, start, "aman", "request.created", "Requested a development environment."),
                event("REQ-1003", 1, 4, start, "manpreet", "request.approved", "L1 approved the request."),
                event("REQ-1003", 2, 4, start, "amit", "request.approved", "L2 approved the request."),
                event("REQ-1003", 3, 4, start, "system", "request.status_changed", "Request status changed from PROVISIONING to ACTIVE."));
        events.forEach(audit::append);
    }

    private static AuditEvent event(String requestId, int index, int daysAfterStart, Instant start, String actor, String action,
                                    String message) {
        return new AuditEvent("demo-" + requestId + "-" + index,
                start.plus(daysAfterStart, ChronoUnit.DAYS).plus(index, ChronoUnit.HOURS),
                "request-service", actor, action, requestId, message);
    }
}
