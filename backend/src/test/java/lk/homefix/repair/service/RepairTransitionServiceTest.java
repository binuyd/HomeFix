package lk.homefix.repair.service;

import lk.homefix.audit.service.AuditService;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.repair.domain.RepairRequest;
import lk.homefix.repair.domain.RepairStatus;
import lk.homefix.repair.repo.RepairRequestRepository;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies state-machine enforcement and audit recording in {@link RepairTransitionService}.
 */
@ExtendWith(MockitoExtension.class)
class RepairTransitionServiceTest {

    @Mock
    private RepairRequestRepository repairRequestRepository;

    @Mock
    private AuditService auditService;

    private RepairTransitionService transitionService;

    /**
     * Initializes the transition gateway with mocked persistence and audit dependencies.
     */
    @BeforeEach
    void setUp() {
        transitionService = new RepairTransitionService(repairRequestRepository, auditService);
    }

    /**
     * Valid transition updates the request status, saves it, and records an audit event.
     */
    @Test
    @DisplayName("valid transition updates status, saves request, and records audit event")
    void appliesValidTransitionAndAudits() throws Exception {
        UUID requestId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID actorId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        RepairRequest request = new RepairRequest(
                actorId,
                UUID.randomUUID(),
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "AC leaking",
                "Water dripping from indoor unit",
                null,
                false,
                null
        );
        setId(request, requestId);
        when(repairRequestRepository.save(request)).thenReturn(request);

        Map<String, String> details = Map.of("reason", "Changed mind");
        RepairRequest result = transitionService.transition(
                request,
                RepairStatus.CANCELLED,
                actorId,
                Role.CUSTOMER,
                details
        );

        assertThat(result.getStatus()).isEqualTo(RepairStatus.CANCELLED);
        verify(repairRequestRepository).save(request);
        verify(auditService).record(
                requestId,
                actorId,
                Role.CUSTOMER,
                "REPAIR_REQUEST_TRANSITION",
                "SUBMITTED",
                "CANCELLED",
                details
        );
    }

    /**
     * Invalid transition throws ConflictException (409) without saving or writing an audit event.
     */
    @Test
    @DisplayName("invalid transition throws ConflictException without saving or auditing")
    void rejectsInvalidTransition() throws Exception {
        UUID requestId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID actorId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        RepairRequest request = new RepairRequest(
                actorId,
                UUID.randomUUID(),
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "AC leaking",
                "Water dripping from indoor unit",
                null,
                false,
                null
        );
        setId(request, requestId);

        assertThatThrownBy(() -> transitionService.transition(
                request,
                RepairStatus.CLOSED,
                actorId,
                Role.CUSTOMER
        ))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("SUBMITTED")
                .hasMessageContaining("CLOSED");

        assertThat(request.getStatus()).isEqualTo(RepairStatus.SUBMITTED);
        verify(repairRequestRepository, never()).save(any());
        verifyNoInteractions(auditService);
    }

    private static void setId(RepairRequest request, UUID id) throws Exception {
        Field idField = request.getClass().getSuperclass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(request, id);
    }
}
