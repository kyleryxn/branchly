package io.branchly.persistence.place;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data access to {@code place} rows. Spring generates the implementation at startup.
 */
interface PlaceJpaRepository extends JpaRepository<PlaceJpaEntity, UUID> {

    /**
     * Finds the place imported from a GeoNames entry.
     *
     * @param geonameId the GeoNames ID
     * @return the place's row, or empty if none has that ID
     */
    Optional<PlaceJpaEntity> findByGeonameId(Long geonameId);

}
