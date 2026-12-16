package lk.homefix.catalog.web;

import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.service.ServiceCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public read endpoint for active service categories.
 */
@RestController
@RequestMapping("/api/v1/categories")
public class ServiceCategoryController {

    private final ServiceCategoryService serviceCategoryService;

    /**
     * Creates the public category controller.
     *
     * @param serviceCategoryService active-catalog read service
     */
    public ServiceCategoryController(ServiceCategoryService serviceCategoryService) {
        this.serviceCategoryService = serviceCategoryService;
    }

    /**
     * Lists active categories in deterministic name order.
     *
     * @return active categories
     */
    @GetMapping
    public List<ServiceCategoryResponse> listActive() {
        return serviceCategoryService.listActive();
    }
}
