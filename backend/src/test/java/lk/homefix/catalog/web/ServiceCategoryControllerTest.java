package lk.homefix.catalog.web;

import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.service.ServiceCategoryService;
import lk.homefix.common.web.RestExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the public category HTTP response contract.
 */
@ExtendWith(MockitoExtension.class)
class ServiceCategoryControllerTest {

    @Mock
    private ServiceCategoryService serviceCategoryService;

    private MockMvc mockMvc;

    /**
     * Builds standalone MVC with the shared API error advice.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ServiceCategoryController(serviceCategoryService))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    /**
     * Returns active categories as a JSON array without authentication requirements.
     */
    @Test
    @DisplayName("GET categories returns active category JSON")
    void listsActiveCategories() throws Exception {
        when(serviceCategoryService.listActive()).thenReturn(List.of(
                new ServiceCategoryResponse(
                        UUID.fromString("20000000-0000-4000-8000-000000000001"),
                        "AC Repair"
                ),
                new ServiceCategoryResponse(
                        UUID.fromString("20000000-0000-4000-8000-000000000002"),
                        "Plumbing"
                )
        ));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("AC Repair"))
                .andExpect(jsonPath("$[1].name").value("Plumbing"))
                .andExpect(jsonPath("$[0].id").exists());
    }

    /**
     * Returns an empty JSON array when no categories are active.
     */
    @Test
    @DisplayName("GET categories returns empty array when catalog is empty")
    void returnsEmptyCatalog() throws Exception {
        when(serviceCategoryService.listActive()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
