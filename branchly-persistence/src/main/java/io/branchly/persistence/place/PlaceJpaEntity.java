package io.branchly.persistence.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.PlaceType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA mapping for the {@code place} table and its two child tables. Kept separate from the domain
 * {@code Place}; convert with {@link #fromDomain} and {@link #toDomain}.
 *
 * <p>The names and parents are {@code @ElementCollection}s: rows with no identity of their own, owned by the
 * place. Saving a place rewrites its rows in both tables, and {@code @OrderColumn} keeps them in order.
 */
@Entity
@Table(name = "place")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; application code uses fromDomain
class PlaceJpaEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceType type;

    @Column(nullable = false)
    private String primaryName;

    private String primaryLanguage;

    private Long geonameId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "place_name", joinColumns = @JoinColumn(name = "place_id"))
    @OrderColumn(name = "sort_order")
    private List<PlaceNameEmbeddable> alternateNames = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "place_parent", joinColumns = @JoinColumn(name = "place_id"))
    @OrderColumn(name = "sort_order")
    private List<PlaceParentEmbeddable> parents = new ArrayList<>();

    /**
     * Copies a domain place into a new entity.
     *
     * @param place the domain place
     * @return an entity ready to persist
     */
    static PlaceJpaEntity fromDomain(Place place) {
        var entity = new PlaceJpaEntity();

        entity.id = place.id().id();
        entity.type = place.type();
        entity.primaryName = place.primaryName().name();
        entity.primaryLanguage = place.primaryName().language();
        entity.geonameId = place.geonameId();
        place.alternateNames().forEach(name -> entity.alternateNames.add(PlaceNameEmbeddable.fromDomain(name)));
        place.parents().forEach(parent -> entity.parents.add(PlaceParentEmbeddable.fromDomain(parent)));

        return entity;
    }

    /**
     * Rebuilds the domain place, running all of its validation again.
     *
     * @return the domain place
     */
    Place toDomain() {
        return new Place(
                new PlaceID(id),
                type,
                new PlaceName(primaryName, primaryLanguage, null),
                alternateNames.stream().map(PlaceNameEmbeddable::toDomain).toList(),
                parents.stream().map(PlaceParentEmbeddable::toDomain).toList(),
                geonameId);
    }

}
