package lk.homefix.asset.web;

import lk.homefix.asset.dto.AssetResponse;
import lk.homefix.asset.dto.UpsertAssetRequest;
import lk.homefix.asset.service.AssetService;
import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.common.web.RestExceptionHandler;
import lk.homefix.user.domain.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises individual asset update and delete routes with authenticated principal binding.
 */
@ExtendWith(MockitoExtension.class)
class AssetItemControllerTest {

    @Mock
    private AssetService assetService;

    private MockMvc mockMvc;
    private AuthenticatedUser principal;

    /**
     * Builds MVC with the authenticated principal resolver and shared error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AssetItemController(assetService))
                .setControllerAdvice(new RestExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
        principal = new AuthenticatedUser(
                UUID.fromString("250e136e-931b-455b-b703-4bb1a89c1547"),
                "asset-owner@example.test",
                Role.CUSTOMER
        );
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                )
        );
    }

    /**
     * Clears thread-local test authentication after each request scenario.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Updates an asset through the service using the principal ID and path asset ID.
     */
    @Test
    @DisplayName("PUT asset passes principal and path IDs to the owner-scoped service")
    void updatesAssetForPrincipal() throws Exception {
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(assetService.updateOwnAsset(eq(principal.id()), eq(assetId), any(UpsertAssetRequest.class)))
                .thenReturn(new AssetResponse(
                        assetId, propertyId, "Updated AC", "AC", null, null, null, null, null
                ));

        mockMvc.perform(put("/api/v1/assets/{assetId}", assetId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Updated AC","category":"AC"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated AC"));

        verify(assetService).updateOwnAsset(eq(principal.id()), eq(assetId), any(UpsertAssetRequest.class));
    }

    /**
     * Deletes an asset through the service using the principal ID and path asset ID.
     */
    @Test
    @DisplayName("DELETE asset delegates owner-scoped deletion and returns no content")
    void deletesAssetForPrincipal() throws Exception {
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");

        mockMvc.perform(delete("/api/v1/assets/{assetId}", assetId))
                .andExpect(status().isNoContent());

        verify(assetService).deleteOwnAsset(principal.id(), assetId);
    }
}
