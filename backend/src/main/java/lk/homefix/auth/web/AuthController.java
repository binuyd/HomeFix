package lk.homefix.auth.web;

import jakarta.validation.Valid;
import lk.homefix.auth.dto.AuthTokenResponse;
import lk.homefix.auth.dto.LoginRequest;
import lk.homefix.auth.dto.RefreshRequest;
import lk.homefix.auth.dto.RegisterRequest;
import lk.homefix.auth.service.AuthService;
import lk.homefix.user.dto.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoints for account authentication and registration.
 *
 * <p>The controller performs request binding and validation only; registration
 * rules, password hashing and persistence remain in {@link AuthService}.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * Creates the auth controller with its application service.
     *
     * @param authService registration and authentication operations
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Registers a customer or technician account.
     *
     * @param request validated account details
     * @return public-safe representation of the created user
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /**
     * Authenticates credentials and returns a bearer token pair.
     *
     * @param request validated email and password
     * @return access and refresh tokens with safe account details
     */
    @PostMapping("/login")
    public AuthTokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Rotates a refresh credential and returns a replacement token pair.
     *
     * @param request validated refresh token
     * @return new access and refresh tokens with safe account details
     */
    @PostMapping("/refresh")
    public AuthTokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }
}
