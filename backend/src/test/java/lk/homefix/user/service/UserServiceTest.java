package lk.homefix.user.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.dto.UpdateUserRequest;
import lk.homefix.user.repo.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exercises profile retrieval and updates through the owning account UUID.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    /**
     * Returns the safe profile for an existing authenticated account.
     */
    @Test
    @DisplayName("existing account returns a safe profile")
    void getsExistingProfile() {
        UUID userId = UUID.fromString("b31c8472-e982-4a74-9f8d-a7fdc8d35de7");
        User user = new User(
                "profile@example.test",
                "bcrypt-hash",
                "Profile User",
                "+94771111111",
                Role.CUSTOMER
        );
        setId(user, userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        var response = new UserService(userRepository).getProfile(userId);

        assertThat(response.id()).isEqualTo(userId);
        assertThat(response.fullName()).isEqualTo("Profile User");
        assertThat(response.phone()).isEqualTo("+94771111111");
        verify(userRepository).findById(userId);
    }

    /**
     * Updates only display name and optional phone for the owned account.
     */
    @Test
    @DisplayName("profile update trims name and phone")
    void updatesEditableProfileFields() {
        UUID userId = UUID.fromString("b31c8472-e982-4a74-9f8d-a7fdc8d35de7");
        User user = new User(
                "profile@example.test",
                "bcrypt-hash",
                "Old Name",
                null,
                Role.TECHNICIAN
        );
        setId(user, userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        var response = new UserService(userRepository).updateProfile(
                userId,
                new UpdateUserRequest("  Updated Name  ", " +94 77 123 4567 ")
        );

        assertThat(response.fullName()).isEqualTo("Updated Name");
        assertThat(response.phone()).isEqualTo("+94 77 123 4567");
        assertThat(response.role()).isEqualTo(Role.TECHNICIAN);
    }

    /**
     * Maps a missing account to the shared not-found domain failure.
     */
    @Test
    @DisplayName("unknown account UUID returns not-found failure")
    void missingAccountReturnsNotFound() {
        UUID userId = UUID.fromString("9c8bdf60-a6aa-4c83-a1ca-e21ce2cb9b4f");
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new UserService(userRepository).getProfile(userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Authenticated user was not found");
    }

    private void setId(User user, UUID id) {
        try {
            java.lang.reflect.Field field = lk.homefix.common.BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not set test entity id", exception);
        }
    }
}
