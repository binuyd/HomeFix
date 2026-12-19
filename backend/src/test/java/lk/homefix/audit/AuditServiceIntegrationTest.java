package lk.homefix.audit;

import lk.homefix.audit.domain.AuditEvent;
import lk.homefix.audit.service.AuditService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies that {@link AuditService} persists events to PostgreSQL and that the database
 * immutability trigger rejects direct SQL {@code UPDATE} and {@code DELETE} statements.
 */
@SpringBootTest
@ActiveProfiles("test")
class AuditServiceIntegrationTest {

    @Autowired
    private AuditService auditService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Records an audit event, confirms it is persisted and readable, and verifies that
     * direct SQL UPDATE and DELETE on {@code audit_event} both fail.
     */
    @Test
    @DisplayName("audit event is stored and direct SQL UPDATE and DELETE are rejected by trigger")
    void storesEventAndRejectsSqlUpdateAndDelete() {
        UUID repairRequestId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();

        AuditEvent saved = auditService.record(
                repairRequestId,
                actorUserId,
                Role.CUSTOMER,
                "REPAIR_REQUEST_TRANSITION",
                "SUBMITTED",
                "QUOTED",
                Map.of("reason", "Quotation submitted")
        );

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();

        List<AuditEvent> timeline = auditService.listForRequest(repairRequestId);
        assertThat(timeline).hasSize(1);
        assertThat(timeline.get(0).getId()).isEqualTo(saved.getId());
        assertThat(timeline.get(0).getActorUserId()).isEqualTo(actorUserId);
        assertThat(timeline.get(0).getActorRole()).isEqualTo(Role.CUSTOMER);
        assertThat(timeline.get(0).getEventType()).isEqualTo("REPAIR_REQUEST_TRANSITION");
        assertThat(timeline.get(0).getFromStatus()).isEqualTo("SUBMITTED");
        assertThat(timeline.get(0).getToStatus()).isEqualTo("QUOTED");
        assertThat(timeline.get(0).getDetailsJson()).contains("Quotation submitted");

        // Evidence must not be editable: direct SQL UPDATE must fail.
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE audit_event SET to_status = 'TAMPERED' WHERE id = ?",
                saved.getId()
        ))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("audit_event is append-only");

        // Evidence must not be removable: direct SQL DELETE must fail.
        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM audit_event WHERE id = ?",
                saved.getId()
        ))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("audit_event is append-only");
    }
}
