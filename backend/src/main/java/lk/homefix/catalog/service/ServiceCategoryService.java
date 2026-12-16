package lk.homefix.catalog.service;

import lk.homefix.catalog.dto.ServiceCategoryResponse;
import lk.homefix.catalog.dto.UpsertServiceCategoryRequest;
import lk.homefix.catalog.domain.ServiceCategory;
import lk.homefix.catalog.repo.ServiceCategoryRepository;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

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

    /**
     * Creates a service category with a normalized unique name.
     *
     * @param request category name and active state
     * @return created public category representation
     * @throws ConflictException if the name is already in use
     */
    @Transactional
    public ServiceCategoryResponse create(UpsertServiceCategoryRequest request) {
        String name = normalizeName(request.name());
        if (serviceCategoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A service category with this name already exists");
        }

        ServiceCategory category = new ServiceCategory(name);
        category.setActive(request.active() == null || request.active());
        return ServiceCategoryResponse.from(serviceCategoryRepository.save(category));
    }

    /**
     * Updates a category name and active state.
     *
     * @param id category UUID
     * @param request category name and active state
     * @return updated public category representation
     * @throws NotFoundException if the category does not exist
     * @throws ConflictException if another category uses the name
     */
    @Transactional
    public ServiceCategoryResponse update(UUID id, UpsertServiceCategoryRequest request) {
        ServiceCategory category = serviceCategoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Service category was not found"));
        String name = normalizeName(request.name());

        if (!category.getName().equalsIgnoreCase(name)
                && serviceCategoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A service category with this name already exists");
        }

        category.setName(name);
        category.setActive(request.active() == null ? category.isActive() : request.active());
        return ServiceCategoryResponse.from(serviceCategoryRepository.save(category));
    }

    private String normalizeName(String name) {
        return name.trim().replaceAll("\\s+", " ");
    }
}
