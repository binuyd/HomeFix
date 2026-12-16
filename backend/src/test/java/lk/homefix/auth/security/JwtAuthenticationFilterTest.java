package lk.homefix.auth.security;

import jakarta.servlet.FilterChain;
import lk.homefix.auth.dto.AccessTokenClaims;
import lk.homefix.auth.service.JwtService;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies bearer extraction and identity construction by the JWT filter.
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private FilterChain filterChain;

    /**
     * Prevents one test's authentication from leaking into another test thread.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Authenticates a valid bearer token with the matching role authority.
     */
    @Test
    @DisplayName("valid bearer token sets user principal and role authority")
    void authenticatesValidBearerToken() throws Exception {
        UUID userId = UUID.fromString("6c4df391-584d-4c67-b755-90baa73f711a");
        when(jwtService.validateAccessToken("signed.jwt.token")).thenReturn(Optional.of(
                new AccessTokenClaims(
                        userId,
                        "person@example.test",
                        Role.TECHNICIAN,
                        Instant.now().minusSeconds(10),
                        Instant.now().plusSeconds(300)
                )
        ));
        MockHttpServletRequest request = requestWithAuthorization("Bearer signed.jwt.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtAuthenticationFilter(jwtService).doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal())
                .isEqualTo(new AuthenticatedUser(userId, "person@example.test", Role.TECHNICIAN));
        assertThat(authentication.getName()).isEqualTo("person@example.test");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_TECHNICIAN");
        verify(jwtService).validateAccessToken("signed.jwt.token");
        verify(filterChain).doFilter(request, response);
    }

    /**
     * Leaves the request anonymous when the JWT validator rejects the bearer token.
     */
    @Test
    @DisplayName("invalid bearer token does not authenticate request")
    void leavesInvalidBearerAnonymous() throws Exception {
        when(jwtService.validateAccessToken("invalid.token")).thenReturn(Optional.empty());
        MockHttpServletRequest request = requestWithAuthorization("Bearer invalid.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtAuthenticationFilter(jwtService).doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    /**
     * Ignores absent, non-Bearer, empty and whitespace-separated authorization values.
     */
    @Test
    @DisplayName("malformed or missing authorization header remains anonymous")
    void ignoresMalformedAuthorizationHeaders() throws Exception {
        for (String authorization : new String[]{null, "Basic abc", "Bearer ", "Bearer a b"}) {
            SecurityContextHolder.clearContext();
            MockHttpServletRequest request = requestWithAuthorization(authorization);
            MockHttpServletResponse response = new MockHttpServletResponse();

            new JwtAuthenticationFilter(jwtService).doFilter(request, response, filterChain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        }
        verify(filterChain, org.mockito.Mockito.times(4)).doFilter(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
        org.mockito.Mockito.verifyNoInteractions(jwtService);
    }

    private MockHttpServletRequest requestWithAuthorization(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }
}
