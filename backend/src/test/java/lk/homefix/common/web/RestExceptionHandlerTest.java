package lk.homefix.common.web;

import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that each domain exception is represented by the shared JSON error contract.
 */
class RestExceptionHandlerTest {

    private MockMvc mockMvc;

    /**
     * Builds a standalone MVC test slice around the exception-triggering controller
     * and the production advice, so no database or security filter can mask responses.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ExceptionController())
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Verifies not-found exceptions return HTTP 404 and the stable ApiError fields.
     */
    @Test
    @DisplayName("not-found exception returns 404 ApiError JSON")
    void notFoundReturnsApiError() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/test/not-found"));
    }

    /**
     * Verifies conflict exceptions return HTTP 409 and the stable ApiError fields.
     */
    @Test
    @DisplayName("conflict exception returns 409 ApiError JSON")
    void conflictReturnsApiError() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    /**
     * Verifies forbidden exceptions return HTTP 403 and the stable ApiError fields.
     */
    @Test
    @DisplayName("forbidden exception returns 403 ApiError JSON")
    void forbiddenReturnsApiError() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("FORBIDDEN"))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    /**
     * Verifies service validation exceptions return HTTP 400 and the stable ApiError fields.
     */
    @Test
    @DisplayName("validation exception returns 400 ApiError JSON")
    void validationReturnsApiError() throws Exception {
        mockMvc.perform(get("/test/validation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    /**
     * Test-only controller that triggers each shared domain exception.
     */
    @RestController
    static class ExceptionController {

        /** Throws a not-found exception for the HTTP 404 scenario. */
        @GetMapping("/test/not-found")
        void notFound() {
            throw new NotFoundException("Requested resource was not found");
        }

        /** Throws a conflict exception for the HTTP 409 scenario. */
        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflictException("Operation conflicts with current state");
        }

        /** Throws a forbidden exception for the HTTP 403 scenario. */
        @GetMapping("/test/forbidden")
        void forbidden() {
            throw new ForbiddenException("The current role cannot access this resource");
        }

        /** Throws a validation exception for the HTTP 400 scenario. */
        @GetMapping("/test/validation")
        void validation() {
            throw new ValidationException("The supplied values are invalid");
        }
    }
}
