package lk.homefix.asset.repo;

import lk.homefix.asset.domain.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for property assets.
 */
public interface AssetRepository extends JpaRepository<Asset, UUID> {

    /**
     * Lists assets registered under one property, newest first.
     *
     * @param propertyId UUID of the owning property
     * @return assets for that property in reverse creation order
     */
    List<Asset> findAllByPropertyIdOrderByCreatedAtDesc(UUID propertyId);

    /**
     * Finds an asset only when it is registered under the supplied property.
     *
     * @param id asset UUID
     * @param propertyId expected owning property UUID
     * @return matching asset, if present
     */
    Optional<Asset> findByIdAndPropertyId(UUID id, UUID propertyId);
}
