package lk.homefix.user.dto;

import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the API response mapping never includes authentication credentials.
 */
class UserResponseTest {

    /**
     * Maps profile fields while leaving the stored password hash out of the response.
     */
    @Test
    @DisplayName("response mapping excludes password hash")
    void responseDoesNotExposePasswordHash() {
        User user = new User(
                "person@example.test",
                "$2a$10$stored-password-hash",
                "Home Fix User",
                "+94770000000",
                Role.TECHNICIAN
        );

        UserResponse response = UserResponse.from(user);

        assertThat(response.email()).isEqualTo(user.getEmail());
        assertThat(response.fullName()).isEqualTo(user.getFullName());
        assertThat(response.role()).isEqualTo(Role.TECHNICIAN);
        assertThat(UserResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("passwordHash", "password");
    }
}
