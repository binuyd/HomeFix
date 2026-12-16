package lk.homefix.auth.service;

import lk.homefix.auth.dto.RegisterRequest;
import lk.homefix.auth.dto.AuthTokenResponse;
import lk.homefix.auth.dto.LoginRequest;
import lk.homefix.auth.dto.RefreshRequest;
import lk.homefix.auth.dto.RefreshTokenRotation;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.UnauthorizedException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.dto.UserResponse;
import lk.homefix.user.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/**
 * Coordinates authentication-related account operations in the auth service layer.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    /**
     * Creates the auth service with persistence and password hashing dependencies.
     *
     * @param userRepository user account persistence
     * @param passwordEncoder configured password hashing implementation
     * @param jwtService access-token issuer
     * @param refreshTokenService refresh-token issuer
     */
    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    /**
     * Registers a customer or technician account and returns its safe API representation.
     *
     * <p>Email addresses are normalized before the uniqueness check so differently
     * cased variants cannot create separate accounts. Administrative access must be
     * provisioned out-of-band and is never granted through self-registration.</p>
     *
     * @param request validated registration details
     * @return public-safe response for the created account
     * @throws ForbiddenException when the requested role is ADMIN
     * @throws ConflictException when the normalized email is already registered
     * @throws ValidationException when required service-level values are missing
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (request.role() == null) {
            throw new ValidationException("A role is required for registration");
        }
        if (request.role() == Role.ADMIN) {
            throw new ForbiddenException("Administrative accounts cannot be self-registered");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                request.phone(),
                request.role()
        );
        return UserResponse.from(userRepository.save(user));
    }

    /**
     * Authenticates a user and issues a signed access token and persisted refresh token.
     *
     * <p>Unknown emails, incorrect passwords and disabled accounts use the same
     * response so the endpoint does not reveal which account state failed.</p>
     *
     * @param request validated login credentials
     * @return bearer tokens and safe user details
     * @throws UnauthorizedException when credentials are invalid or the account is disabled
     */
    @Transactional
    public AuthTokenResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        RefreshTokenRotation refreshToken = refreshTokenService.issue(user);
        return new AuthTokenResponse(
                accessToken,
                refreshToken.refreshToken(),
                "Bearer",
                UserResponse.from(user)
        );
    }

    /**
     * Exchanges an active refresh token for a new access and refresh token pair.
     *
     * <p>The refresh-token service locks and revokes the existing credential before
     * issuing its replacement, ensuring each refresh token can be used only once.</p>
     *
     * @param request validated refresh credential
     * @return replacement bearer credentials and safe user details
     * @throws UnauthorizedException when the credential is invalid, expired or reused
     */
    @Transactional
    public AuthTokenResponse refresh(RefreshRequest request) {
        Optional<RefreshTokenRotation> rotated = refreshTokenService.rotate(request.refreshToken());
        RefreshTokenRotation replacement = rotated
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired refresh token"));
        User user = replacement.user();
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());

        return new AuthTokenResponse(
                accessToken,
                replacement.refreshToken(),
                "Bearer",
                UserResponse.from(user)
        );
    }
}
