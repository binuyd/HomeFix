package lk.homefix.repair.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;

import static lk.homefix.repair.domain.RepairStatus.CANCELLED;
import static lk.homefix.repair.domain.RepairStatus.CLOSED;
import static lk.homefix.repair.domain.RepairStatus.COMPLETED_BY_TECH;
import static lk.homefix.repair.domain.RepairStatus.DECLINED;
import static lk.homefix.repair.domain.RepairStatus.IN_PROGRESS;
import static lk.homefix.repair.domain.RepairStatus.PAYMENT_PENDING;
import static lk.homefix.repair.domain.RepairStatus.QUOTED;
import static lk.homefix.repair.domain.RepairStatus.QUOTE_APPROVED;
import static lk.homefix.repair.domain.RepairStatus.SCHEDULED;
import static lk.homefix.repair.domain.RepairStatus.SUBMITTED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies every allowed and rejected transition in the {@link RepairStatus} state machine.
 */
class RepairStatusTest {

    /**
     * Checks the full 10x10 state-pair transition matrix, including null targets,
     * self-transitions, and terminal states.
     */
    @Test
    @DisplayName("repair status transition matrix matches AGENTS.md §5.1")
    void checksEveryTransitionPair() {
        Map<RepairStatus, RepairStatus[]> allowed = new EnumMap<>(RepairStatus.class);
        allowed.put(SUBMITTED, new RepairStatus[]{QUOTED, DECLINED, CANCELLED});
        allowed.put(QUOTED, new RepairStatus[]{QUOTE_APPROVED, SUBMITTED, CANCELLED});
        allowed.put(QUOTE_APPROVED, new RepairStatus[]{SCHEDULED, CANCELLED});
        allowed.put(SCHEDULED, new RepairStatus[]{IN_PROGRESS, CANCELLED});
        allowed.put(IN_PROGRESS, new RepairStatus[]{COMPLETED_BY_TECH});
        allowed.put(COMPLETED_BY_TECH, new RepairStatus[]{PAYMENT_PENDING, IN_PROGRESS, CLOSED});
        allowed.put(PAYMENT_PENDING, new RepairStatus[]{CLOSED});
        allowed.put(CLOSED, new RepairStatus[]{});
        allowed.put(CANCELLED, new RepairStatus[]{});
        allowed.put(DECLINED, new RepairStatus[]{});

        for (RepairStatus current : RepairStatus.values()) {
            for (RepairStatus next : RepairStatus.values()) {
                boolean expected = contains(allowed.get(current), next);
                assertThat(current.canTransitionTo(next))
                        .as("transition %s -> %s", current, next)
                        .isEqualTo(expected);
            }
            assertThat(current.canTransitionTo(null))
                    .as("transition %s -> null", current)
                    .isFalse();
        }
    }

    /**
     * Explicitly verifies representative invalid transitions that must be rejected (409 Conflict).
     */
    @Test
    @DisplayName("rejects skipping steps, cancelling after start, and reopening closed requests")
    void rejectsRepresentativeInvalidTransitions() {
        // Cannot skip quotation/appointment to start or close directly from SUBMITTED.
        assertThat(SUBMITTED.canTransitionTo(IN_PROGRESS)).isFalse();
        assertThat(SUBMITTED.canTransitionTo(CLOSED)).isFalse();

        // Cannot cancel once work has started or completed.
        assertThat(IN_PROGRESS.canTransitionTo(CANCELLED)).isFalse();
        assertThat(COMPLETED_BY_TECH.canTransitionTo(CANCELLED)).isFalse();
        assertThat(PAYMENT_PENDING.canTransitionTo(CANCELLED)).isFalse();

        // Terminal states cannot transition to any state (post-close issues use a warranty claim).
        assertThat(CLOSED.canTransitionTo(IN_PROGRESS)).isFalse();
        assertThat(CLOSED.canTransitionTo(SUBMITTED)).isFalse();
        assertThat(CANCELLED.canTransitionTo(SUBMITTED)).isFalse();
        assertThat(DECLINED.canTransitionTo(QUOTED)).isFalse();
    }

    private boolean contains(RepairStatus[] states, RepairStatus candidate) {
        for (RepairStatus state : states) {
            if (state == candidate) {
                return true;
            }
        }
        return false;
    }
}
