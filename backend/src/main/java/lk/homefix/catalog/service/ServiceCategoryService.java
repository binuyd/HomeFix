package lk.homefix.catalog.service;

import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.repo.ServiceCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reads categories that customers and technicians may select for work.
 */
@Service
public class ServiceCategoryService {

    private final ServiceCategoryRepository serviceCategoryRepository;

    /**
     * Creates the catalog read service.
     *
     * @param serviceCategoryRepository category persistence port
     */
    public ServiceCategoryService(ServiceCategoryRepository serviceCategoryRepository) {
        this.serviceCategoryRepository = serviceCategoryRepository;
    }

    /**
     * Returns only active categories in name order.
     *
     * @return active category representations
     */
    @Transactional(readOnly = true)
    public List<ServiceCategoryResponse> listActive() {
        return serviceCategoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(ServiceCategoryResponse::from)
                .toList();
    }
}
