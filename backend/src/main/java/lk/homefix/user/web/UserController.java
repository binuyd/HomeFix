package lk.homefix.user.web;

import jakarta.validation.Valid;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.user.dto.UpdateUserRequest;
import lk.homefix.user.dto.UserResponse;
import lk.homefix.user.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Own-profile endpoints for the currently authenticated HomeFix account.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    /**
     * Creates the account profile controller.
     *
     * @param userService account profile operations
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Returns the authenticated account's public-safe profile.
     *
     * @param principal validated JWT account principal
     * @return current account profile
     */
    @GetMapping("/me")
    public UserResponse getMe(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return userService.getProfile(principal.id());
    }

    /**
     * Updates editable fields on the authenticated account's profile.
     *
     * @param principal validated JWT account principal
     * @param request validated profile fields
     * @return updated account profile
     */
    @PutMapping("/me")
    public UserResponse updateMe(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return userService.updateProfile(principal.id(), request);
    }
}
