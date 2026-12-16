package lk.homefix.catalog.web;

import jakarta.validation.Valid;
import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.dto.UpsertServiceCategoryRequest;
import lk.homefix.catalog.service.ServiceCategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Administrator endpoints for maintaining the service-category catalog.
 */
@RestController
@RequestMapping("/api/v1/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCategoryController {

    private final ServiceCategoryService serviceCategoryService;

    /**
     * Creates the administrator category controller.
     *
     * @param serviceCategoryService category create and update operations
     */
    public AdminCategoryController(ServiceCategoryService serviceCategoryService) {
        this.serviceCategoryService = serviceCategoryService;
    }

    /**
     * Creates a service category.
     *
     * @param request category name and active state
     * @return created category
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceCategoryResponse create(
            @Valid @RequestBody UpsertServiceCategoryRequest request
    ) {
        return serviceCategoryService.create(request);
    }

    /**
     * Updates a service category.
     *
     * @param id category UUID
     * @param request category name and active state
     * @return updated category
     */
    @PutMapping("/{id}")
    public ServiceCategoryResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpsertServiceCategoryRequest request
    ) {
        return serviceCategoryService.update(id, request);
    }
}
