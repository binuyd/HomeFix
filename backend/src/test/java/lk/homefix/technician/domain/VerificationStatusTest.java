package lk.homefix.technician.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies every allowed and rejected technician-verification transition.
 */
class VerificationStatusTest {

    /**
     * Checks the full state-pair matrix, including self-transitions and terminal rejection.
     */
    @Test
    @DisplayName("verification transition matrix matches technician onboarding workflow")
    void checksEveryTransitionPair() {
        Map<VerificationStatus, VerificationStatus[]> allowed = new EnumMap<>(VerificationStatus.class);
        allowed.put(VerificationStatus.PENDING, new VerificationStatus[] {
                VerificationStatus.APPROVED,
                VerificationStatus.REJECTED
        });
        allowed.put(VerificationStatus.APPROVED, new VerificationStatus[] {
                VerificationStatus.SUSPENDED
        });
        allowed.put(VerificationStatus.REJECTED, new VerificationStatus[] {});
        allowed.put(VerificationStatus.SUSPENDED, new VerificationStatus[] {
                VerificationStatus.APPROVED
        });

        for (VerificationStatus current : VerificationStatus.values()) {
            for (VerificationStatus next : VerificationStatus.values()) {
                boolean expected = contains(allowed.get(current), next);
                assertThat(current.canTransitionTo(next))
                        .as("transition %s -> %s", current, next)
                        .isEqualTo(expected);
            }
        }

        assertThat(VerificationStatus.PENDING.canTransitionTo(null)).isFalse();
    }

    private boolean contains(VerificationStatus[] states, VerificationStatus candidate) {
        for (VerificationStatus state : states) {
            if (state == candidate) {
                return true;
            }
        }
        return false;
    }
}
