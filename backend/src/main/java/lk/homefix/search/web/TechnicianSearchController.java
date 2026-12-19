package lk.homefix.search.web;

import lk.homefix.auth.security.AuthenticatedUser;
import lk.homefix.search.dto.TechnicianSearchResult;
import lk.homefix.search.service.SearchService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Customer endpoint for property-anchored technician discovery.
 */
@RestController
@RequestMapping("/api/v1/technicians")
@PreAuthorize("hasRole('CUSTOMER')")
public class TechnicianSearchController {

    private final SearchService searchService;

    /**
     * Creates the technician search controller.
     *
     * @param searchService property-anchored technician discovery service
     */
    public TechnicianSearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /**
     * Searches approved technicians near the customer's selected property.
     *
     * @param principal authenticated customer principal
     * @param propertyId target property UUID (ownership is verified by the service)
     * @param categoryId requested service category UUID
     * @param radiusKm optional maximum road distance in kilometres
     * @return eligible technicians sorted by road distance ascending
     */
    @GetMapping("/search")
    public List<TechnicianSearchResult> search(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam("propertyId") UUID propertyId,
            @RequestParam("categoryId") UUID categoryId,
            @RequestParam(value = "radiusKm", required = false) Double radiusKm
    ) {
        return searchService.search(principal.id(), propertyId, categoryId, radiusKm);
    }
}
