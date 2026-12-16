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
import org.hamcrest.Matchers;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the property asset routes and authenticated principal binding.
 */
@ExtendWith(MockitoExtension.class)
class AssetControllerTest {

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
                .standaloneSetup(new AssetController(assetService))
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
     * Lists assets using the authenticated owner ID and property path ID.
     */
    @Test
    @DisplayName("GET property assets passes principal and property IDs to service")
    void listsAssetsForPrincipalProperty() throws Exception {
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        when(assetService.listOwnPropertyAssets(principal.id(), propertyId)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/properties/{propertyId}/assets", propertyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(assetService).listOwnPropertyAssets(principal.id(), propertyId);
    }

    /**
     * Creates an asset using validated input and the authenticated owner/property identifiers.
     */
    @Test
    @DisplayName("POST property assets creates an asset through the owner-scoped service")
    void createsAssetForPrincipalProperty() throws Exception {
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");
        UUID assetId = UUID.fromString("3d9a55dc-a42e-4f47-8fea-594eea6f35b7");
        when(assetService.createOwnPropertyAsset(eq(principal.id()), eq(propertyId), any(UpsertAssetRequest.class)))
                .thenReturn(new AssetResponse(
                        assetId, propertyId, "Living room AC", "AC", null, null, null, null, null
                ));

        mockMvc.perform(post("/api/v1/properties/{propertyId}/assets", propertyId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Living room AC","category":"AC"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(assetId.toString()))
                .andExpect(jsonPath("$.warrantyExpiryDate").value(Matchers.nullValue()));

        verify(assetService).createOwnPropertyAsset(eq(principal.id()), eq(propertyId), any(UpsertAssetRequest.class));
    }

    /**
     * Rejects asset creation when required identifying fields are blank.
     */
    @Test
    @DisplayName("POST property assets rejects blank name and category")
    void rejectsInvalidAssetRequest() throws Exception {
        UUID propertyId = UUID.fromString("cb8a0cb3-a9c8-41ac-b9fa-fc81879e9eba");

        mockMvc.perform(post("/api/v1/properties/{propertyId}/assets", propertyId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","category":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
