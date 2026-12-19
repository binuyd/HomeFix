package lk.homefix.search.service;

import lk.homefix.common.exception.ValidationException;
import lk.homefix.property.dto.PropertyResponse;
import lk.homefix.property.service.PropertyService;
import lk.homefix.search.dto.TechnicianSearchResult;
import lk.homefix.search.routing.RoutingClient.RouteMetrics;
import lk.homefix.search.routing.RoutingClient.RoutingPoint;
import lk.homefix.technician.dto.CandidateServiceArea;
import lk.homefix.technician.dto.PublicTechnicianResponse;
import lk.homefix.technician.service.TechnicianSearchLookupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SearchService} v1: property ownership, eligibility, smallest-area selection, and sorting.
 */
@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROPERTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CATEGORY_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Mock
    private PropertyService propertyService;

    @Mock
    private TechnicianSearchLookupService technicianSearchLookupService;

    @Mock
    private RouteDistanceService routeDistanceService;

    private SearchService searchService;

    /**
     * Initializes SearchService with mocked property, lookup, and route-distance dependencies.
     */
    @BeforeEach
    void setUp() {
        searchService = new SearchService(
                propertyService,
                technicianSearchLookupService,
                routeDistanceService
        );
    }

    /**
     * Keeps each technician's smallest eligible service-area distance, excludes ineligible or unroutable areas,
     * and sorts results by road distance ascending.
     */
    @Test
    @DisplayName("keeps smallest eligible distance per technician and sorts by distance ascending")
    void keepsSmallestEligibleDistanceAndSortsAscending() {
        PropertyResponse property = new PropertyResponse(
                PROPERTY_ID,
                "Home",
                "123 Galle Rd",
                "Colombo",
                "Colombo",
                6.9271,
                79.8612,
                "House",
                null
        );
        when(propertyService.getOwnProperty(CUSTOMER_ID, PROPERTY_ID)).thenReturn(property);

        UUID techA = UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
        UUID techB = UUID.fromString("bbbb0000-0000-0000-0000-000000000002");
        UUID techOutOfRange = UUID.fromString("cccc0000-0000-0000-0000-000000000003");
        UUID techUnroutable = UUID.fromString("dddd0000-0000-0000-0000-000000000004");

        CandidateServiceArea techAFar = new CandidateServiceArea(techA, "Negombo", 7.2008, 79.8737, 40.0);
        CandidateServiceArea techANear = new CandidateServiceArea(techA, "Mount Lavinia", 6.8301, 79.8630, 15.0);
        CandidateServiceArea techBMain = new CandidateServiceArea(techB, "Nugegoda", 6.8649, 79.8997, 20.0);
        CandidateServiceArea techOutArea = new CandidateServiceArea(techOutOfRange, "Panadura", 6.7132, 79.9026, 10.0);
        CandidateServiceArea techUnroutableArea = new CandidateServiceArea(techUnroutable, "Island", 6.9000, 79.8000, 50.0);

        when(technicianSearchLookupService.findCandidateServiceAreas(
                eq(CATEGORY_ID),
                eq(6.9271),
                eq(79.8612),
                eq(15.0),
                anyInt()
        )).thenReturn(List.of(techAFar, techANear, techBMain, techOutArea, techUnroutableArea));

        RoutingPoint destination = new RoutingPoint(6.9271, 79.8612);
        when(routeDistanceService.getDistances(
                List.of(
                        new RoutingPoint(7.2008, 79.8737),
                        new RoutingPoint(6.8301, 79.8630),
                        new RoutingPoint(6.8649, 79.8997),
                        new RoutingPoint(6.7132, 79.9026),
                        new RoutingPoint(6.9000, 79.8000)
                ),
                destination
        )).thenReturn(List.of(
                Optional.of(new RouteMetrics(14.5, 1800.0)), // techA far (eligible, 14.5 <= 15.0)
                Optional.of(new RouteMetrics(11.2, 1200.0)), // techA near (eligible, smaller)
                Optional.of(new RouteMetrics(8.3, 900.0)),   // techB (eligible, closest overall)
                Optional.of(new RouteMetrics(12.0, 1400.0)), // techOutOfRange (12.0 > area.radiusKm 10.0 -> excluded)
                Optional.empty()                             // unroutable -> excluded
        ));

        when(technicianSearchLookupService.getApprovedProfilesByIds(anySetOrCollection()))
                .thenReturn(Map.of(
                        techA, new PublicTechnicianResponse(techA, "Tech Alpha", "AC specialist", 5, true),
                        techB, new PublicTechnicianResponse(techB, "Tech Beta", "Fast service", 7, true)
                ));

        List<TechnicianSearchResult> results = searchService.search(CUSTOMER_ID, PROPERTY_ID, CATEGORY_ID, 15.0);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).technicianId()).isEqualTo(techB);
        assertThat(results.get(0).distanceKm()).isEqualTo(8.3);
        assertThat(results.get(0).serviceAreaLabel()).isEqualTo("Nugegoda");

        assertThat(results.get(1).technicianId()).isEqualTo(techA);
        assertThat(results.get(1).distanceKm()).isEqualTo(11.2);
        assertThat(results.get(1).serviceAreaLabel()).isEqualTo("Mount Lavinia");
        verify(propertyService).getOwnProperty(CUSTOMER_ID, PROPERTY_ID);
    }

    /**
     * Rounds returned distances to 0.1 km and ensures the result DTO exposes no coordinates.
     */
    @Test
    @DisplayName("rounds returned distance to 0.1 km and omits coordinates")
    void roundsDistanceToOneDecimalAndOmitsCoordinates() {
        PropertyResponse property = new PropertyResponse(
                PROPERTY_ID,
                "Home",
                "123 Galle Rd",
                "Colombo",
                "Colombo",
                6.9271,
                79.8612,
                "House",
                null
        );
        when(propertyService.getOwnProperty(CUSTOMER_ID, PROPERTY_ID)).thenReturn(property);

        UUID techA = UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
        UUID techB = UUID.fromString("bbbb0000-0000-0000-0000-000000000002");

        CandidateServiceArea areaA = new CandidateServiceArea(techA, "Mount Lavinia", 6.8301, 79.8630, 15.0);
        CandidateServiceArea areaB = new CandidateServiceArea(techB, "Nugegoda", 6.8649, 79.8997, 20.0);

        when(technicianSearchLookupService.findCandidateServiceAreas(
                eq(CATEGORY_ID),
                eq(6.9271),
                eq(79.8612),
                eq(15.0),
                anyInt()
        )).thenReturn(List.of(areaA, areaB));

        when(routeDistanceService.getDistances(
                List.of(
                        new RoutingPoint(6.8301, 79.8630),
                        new RoutingPoint(6.8649, 79.8997)
                ),
                new RoutingPoint(6.9271, 79.8612)
        )).thenReturn(List.of(
                Optional.of(new RouteMetrics(11.24, 1200.0)),
                Optional.of(new RouteMetrics(8.36, 900.0))
        ));

        when(technicianSearchLookupService.getApprovedProfilesByIds(anySetOrCollection()))
                .thenReturn(Map.of(
                        techA, new PublicTechnicianResponse(techA, "Tech Alpha", "AC specialist", 5, true),
                        techB, new PublicTechnicianResponse(techB, "Tech Beta", "Fast service", 7, true)
                ));

        List<TechnicianSearchResult> results = searchService.search(CUSTOMER_ID, PROPERTY_ID, CATEGORY_ID, 15.0);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).distanceKm()).isEqualTo(8.4);
        assertThat(results.get(0).serviceAreaLabel()).isEqualTo("Nugegoda");
        assertThat(results.get(1).distanceKm()).isEqualTo(11.2);
        assertThat(results.get(1).serviceAreaLabel()).isEqualTo("Mount Lavinia");
        assertThat(TechnicianSearchResult.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("baseLat", "baseLng", "latitude", "longitude", "lat", "lng");
    }

    /**
     * Falls back to bounding-box candidates with distanceAvailable=false and null distanceKm
     * when the routing service fails.
     */
    @Test
    @DisplayName("returns bounding-box candidates with distanceAvailable=false when routing fails")
    void fallsBackToBoundingBoxCandidatesWhenRoutingFails() {
        PropertyResponse property = new PropertyResponse(
                PROPERTY_ID,
                "Home",
                "123 Galle Rd",
                "Colombo",
                "Colombo",
                6.9271,
                79.8612,
                "House",
                null
        );
        when(propertyService.getOwnProperty(CUSTOMER_ID, PROPERTY_ID)).thenReturn(property);

        UUID techA = UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
        CandidateServiceArea area1 = new CandidateServiceArea(techA, "Colombo", 6.9271, 79.8612, 15.0);
        CandidateServiceArea area2 = new CandidateServiceArea(techA, "Dehiwala", 6.8511, 79.8659, 15.0);

        when(technicianSearchLookupService.findCandidateServiceAreas(
                eq(CATEGORY_ID),
                eq(6.9271),
                eq(79.8612),
                eq(50.0),
                anyInt()
        )).thenReturn(List.of(area1, area2));

        when(routeDistanceService.getDistances(
                List.of(
                        new RoutingPoint(6.9271, 79.8612),
                        new RoutingPoint(6.8511, 79.8659)
                ),
                new RoutingPoint(6.9271, 79.8612)
        )).thenThrow(new IllegalStateException("Routing API timeout"));

        when(technicianSearchLookupService.getApprovedProfilesByIds(anySetOrCollection()))
                .thenReturn(Map.of(
                        techA, new PublicTechnicianResponse(techA, "Tech Alpha", "AC specialist", 5, true)
                ));

        List<TechnicianSearchResult> results = searchService.search(CUSTOMER_ID, PROPERTY_ID, CATEGORY_ID, null);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).technicianId()).isEqualTo(techA);
        assertThat(results.get(0).serviceAreaLabel()).isEqualTo("Colombo");
        assertThat(results.get(0).distanceKm()).isNull();
        assertThat(results.get(0).distanceAvailable()).isFalse();
    }

    /**
     * Rejects non-positive radiusKm values before querying properties or routing.
     */
    @Test
    @DisplayName("rejects non-positive radiusKm")
    void rejectsNonPositiveRadius() {
        assertThatThrownBy(() -> searchService.search(CUSTOMER_ID, PROPERTY_ID, CATEGORY_ID, 0.0))
                .isInstanceOf(ValidationException.class);
    }

    private static java.util.Collection<UUID> anySetOrCollection() {
        return org.mockito.ArgumentMatchers.anyCollection();
    }
}
