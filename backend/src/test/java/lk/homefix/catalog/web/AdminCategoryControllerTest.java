package lk.homefix.catalog.web;

import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.dto.UpsertServiceCategoryRequest;
import lk.homefix.catalog.service.ServiceCategoryService;
import lk.homefix.common.web.RestExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the admin category create and update HTTP contracts.
 */
@ExtendWith(MockitoExtension.class)
class AdminCategoryControllerTest {

    @Mock
    private ServiceCategoryService serviceCategoryService;

    private MockMvc mockMvc;

    /**
     * Builds standalone MVC with shared API error mapping.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AdminCategoryController(serviceCategoryService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Creates a category and returns HTTP 201 with the safe response.
     */
    @Test
    @DisplayName("POST admin category creates and returns 201")
    void createsCategory() throws Exception {
        when(serviceCategoryService.create(any(UpsertServiceCategoryRequest.class)))
                .thenReturn(new ServiceCategoryResponse(
                        UUID.fromString("30000000-0000-4000-8000-000000000011"),
                        "Pool Service"
                ));

        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Pool Service","active":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pool Service"))
                .andExpect(jsonPath("$.id").exists());
    }

    /**
     * Updates an existing category and returns HTTP 200.
     */
    @Test
    @DisplayName("PUT admin category updates and returns 200")
    void updatesCategory() throws Exception {
        UUID id = UUID.fromString("30000000-0000-4000-8000-000000000012");
        when(serviceCategoryService.update(eq(id), any(UpsertServiceCategoryRequest.class)))
                .thenReturn(new ServiceCategoryResponse(id, "Pool Maintenance"));

        mockMvc.perform(put("/api/v1/admin/categories/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Pool Maintenance","active":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Pool Maintenance"));
    }

    /**
     * Rejects blank category names with the shared validation envelope.
     */
    @Test
    @DisplayName("POST admin category rejects blank name")
    void rejectsInvalidName() throws Exception {
        mockMvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","active":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
