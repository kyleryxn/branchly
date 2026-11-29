package io.branchly.domain.place;

import java.util.Objects;

/**
 * A place found in an outside directory such as GeoNames, before it's imported into the gazetteer.
 *
 * @param geonameId the place's ID in GeoNames
 * @param name      its name, as the directory gives it
 * @param type      what kind of place it is, mapped from the directory's own codes
 * @param formatted   the place with its larger places, for telling matches apart: "Andros, South Aegean, Greece"
 * @param matchedName the other name a search found the place by, such as the old Hungarian name
 *                    "Erzsébetváros" for Dumbrăveni, or {@code null} if it was found by its own name
 */
public record DirectoryPlace(long geonameId, String name, PlaceType type, String formatted, String matchedName) {

    /**
     * Checks the place has an ID, a name, and a type, and drops a matched name that's blank or the place's
     * own name.
     *
     * @throws IllegalArgumentException if the ID isn't positive, or the name or type is missing
     */
    public DirectoryPlace {
        if (geonameId <= 0) {
            throw new IllegalArgumentException("A GeoNames ID must be positive, but was " + geonameId);
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A directory place needs a name");
        }

        Objects.requireNonNull(type, "A directory place needs a type");
        formatted = formatted == null || formatted.isBlank() ? name : formatted;

        if (matchedName != null && (matchedName.isBlank() || Place.fold(matchedName).equals(Place.fold(name)))) {
            matchedName = null;
        }
    }

    /**
     * Creates a place found by its own name.
     *
     * @param geonameId the place's ID in GeoNames
     * @param name      its name, as the directory gives it
     * @param type      what kind of place it is
     * @param formatted the place with its larger places
     * @throws IllegalArgumentException if the ID isn't positive, or the name or type is missing
     */
    public DirectoryPlace(long geonameId, String name, PlaceType type, String formatted) {
        this(geonameId, name, type, formatted, null);
    }

    /**
     * Copies this place with the name a search found it by.
     *
     * @param newMatchedName the matching name; dropped if it's blank or the place's own name
     * @return the copy
     */
    public DirectoryPlace withMatchedName(String newMatchedName) {
        return new DirectoryPlace(geonameId, name, type, formatted, newMatchedName);
    }

}
