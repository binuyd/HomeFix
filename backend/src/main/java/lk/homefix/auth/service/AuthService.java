package lk.homefix.auth.service;

import lk.homefix.auth.dto.RegisterRequest;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.ValidationException;
import lk.homefix.user.domain.Role;
import lk.homefix.user.domain.User;
import lk.homefix.user.dto.UserResponse;
import lk.homefix.user.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Coordinates authentication-related account operations in the auth service layer.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Creates the auth service with persistence and password hashing dependencies.
     *
     * @param userRepository user account persistence
     * @param passwordEncoder configured password hashing implementation
     */
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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
}
