package io.branchly.domain.place;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies a {@link Place}.
 *
 * @param id the underlying UUID
 */
public record PlaceID(UUID id) {

    /**
     * Creates a place ID.
     *
     * @param id the underlying UUID
     * @throws NullPointerException if {@code id} is null
     */
    public PlaceID {
        Objects.requireNonNull(id, "Place ID must not be null.");
    }

    /**
     * Generates a new, random place ID.
     *
     * @return a place ID backed by a random (version 4) UUID
     */
    public static PlaceID newId() {
        return new PlaceID(UUID.randomUUID());
    }

}
