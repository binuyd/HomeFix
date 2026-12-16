package lk.homefix.user.service;

import lk.homefix.common.exception.NotFoundException;
import lk.homefix.user.domain.User;
import lk.homefix.user.dto.UpdateUserRequest;
import lk.homefix.user.dto.UserResponse;
import lk.homefix.user.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Handles retrieval and updates of authenticated account profiles.
 *
 * <p>Endpoints pass the JWT subject as the account identifier so a caller cannot
 * read or modify another user's profile by supplying a client-selected user id.</p>
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    /**
     * Creates the account profile service.
     *
     * @param userRepository persisted user account repository
     */
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Returns the profile belonging to the authenticated account.
     *
     * @param userId JWT subject account UUID
     * @return safe public account representation
     * @throws NotFoundException if the account no longer exists
     */
    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID userId) {
        User user = findUser(userId);
        return UserResponse.from(user);
    }

    /**
     * Updates editable profile fields for the authenticated account.
     *
     * @param userId JWT subject account UUID
     * @param request validated display-name and phone values
     * @return updated safe public account representation
     * @throws NotFoundException if the account no longer exists
     */
    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateUserRequest request) {
        User user = findUser(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(normalizeOptionalPhone(request.phone()));
        return UserResponse.from(user);
    }

    private User findUser(UUID userId) {
        if (userId == null) {
            throw new NotFoundException("Authenticated user was not found");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Authenticated user was not found"));
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}
