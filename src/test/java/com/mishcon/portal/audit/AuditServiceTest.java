package com.mishcon.portal.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mishcon.portal.common.events.AuditEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AuditServiceTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private AuditRepository repo;

    @Test
    void storesKafkaEventsOnceAndKeepsTheHashChainIntact() {
        AuditService service = new AuditService(repo);
        AuditEvent event = new AuditEvent("event-1", Instant.parse("2026-12-16T10:00:00.123456789Z"),
                "request-service", "shraddha", "request.created", "REQ-1001", "Requested access");

        service.append(event);
        service.append(event);

        assertEquals(1, repo.count());
        assertEquals(Instant.parse("2026-12-16T10:00:00.123Z"), repo.findByEventId("event-1").orElseThrow().time);
        assertNull(service.firstBroken());
    }

    @Test
    void seedsTwelveLifecycleEntriesAndKeepsTheHashChainIntact() {
        AuditService service = new AuditService(repo);

        new DemoAuditData(repo, service).run();

        assertEquals(12, repo.count());
        assertEquals(4, repo.findAllByOrderBySeqAsc().stream()
                .filter(entry -> entry.requestId.equals("REQ-1001")).count());
        assertNull(service.firstBroken());
    }
}
