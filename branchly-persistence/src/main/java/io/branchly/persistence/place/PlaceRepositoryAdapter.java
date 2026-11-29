package io.branchly.persistence.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * {@link PlaceRepository} backed by Spring Data JPA. Converts between domain and entity at the boundary.
 */
@Repository
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class PlaceRepositoryAdapter implements PlaceRepository {

    /**
     * Spring Data repository for {@code place} rows.
     */
    private final PlaceJpaRepository jpa;

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Place> findById(PlaceID placeId) {
        return jpa.findById(placeId.id()).map(PlaceJpaEntity::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<Place> findByGeonameId(long geonameId) {
        return jpa.findByGeonameId(geonameId).map(PlaceJpaEntity::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Place> findAll() {
        return jpa.findAll().stream()
                .map(PlaceJpaEntity::toDomain)
                .toList();
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code save} merges the new entity into any stored one with the same ID, which replaces its
     * name and parent rows.
     */
    @Override
    public Place save(Place place) {
        return jpa.save(PlaceJpaEntity.fromDomain(place)).toDomain();
    }

}
