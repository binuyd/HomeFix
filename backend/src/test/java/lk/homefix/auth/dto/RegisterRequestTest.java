package lk.homefix.auth.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks required registration fields and formats before auth service processing.
 */
class RegisterRequestTest {

    private static Validator validator;
    private static jakarta.validation.ValidatorFactory validatorFactory;

    /**
     * Creates a Bean Validation validator for DTO constraint tests.
     */
    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    /**
     * Releases the validator factory after all constraint cases have run.
     */
    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    /**
     * Accepts correctly formatted account details with an optional phone number.
     */
    @Test
    @DisplayName("valid registration request has no constraint violations")
    void acceptsValidRequest() {
        RegisterRequest request = new RegisterRequest(
                "person@example.test",
                "strong-password",
                "Home Fix User",
                null,
                Role.CUSTOMER
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    /**
     * Rejects missing values, invalid email, short password and blank display name.
     */
    @Test
    @DisplayName("invalid registration fields produce constraint violations")
    void rejectsInvalidRequest() {
        RegisterRequest request = new RegisterRequest(
                "not-an-email",
                "short",
                " ",
                "x".repeat(33),
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("email", "password", "fullName", "phone", "role");
    }
}
