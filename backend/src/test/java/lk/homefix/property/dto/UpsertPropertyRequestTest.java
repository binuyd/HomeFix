package lk.homefix.property.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies required property fields and geographic coordinate bounds.
 */
class UpsertPropertyRequestTest {

    private static Validator validator;
    private static ValidatorFactory validatorFactory;

    /**
     * Creates a Bean Validation validator for property DTO constraints.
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
     * Accepts inclusive geographic coordinate boundaries and complete property fields.
     */
    @Test
    @DisplayName("valid property request accepts coordinate boundary values")
    void acceptsCoordinateBoundaries() {
        UpsertPropertyRequest request = new UpsertPropertyRequest(
                "Home",
                "1 Main Street",
                "Colombo",
                "Colombo",
                -90.0,
                180.0,
                "HOUSE",
                null
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    /**
     * Rejects latitude or longitude values outside the supported geographic ranges.
     */
    @Test
    @DisplayName("property coordinates outside latitude and longitude ranges are rejected")
    void rejectsOutOfRangeCoordinates() {
        UpsertPropertyRequest request = new UpsertPropertyRequest(
                "Home",
                "1 Main Street",
                "Colombo",
                "Colombo",
                90.1,
                -180.1,
                "HOUSE",
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("latitude", "longitude");
    }

    /**
     * Rejects missing required coordinates and blank property labels.
     */
    @Test
    @DisplayName("required property fields cannot be null or blank")
    void rejectsMissingRequiredFields() {
        UpsertPropertyRequest request = new UpsertPropertyRequest(
                " ",
                "1 Main Street",
                "Colombo",
                "Colombo",
                null,
                null,
                "HOUSE",
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("name", "latitude", "longitude");
    }
}
