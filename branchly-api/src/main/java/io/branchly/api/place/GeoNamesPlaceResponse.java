package io.branchly.api.place;

import io.branchly.domain.place.DirectoryPlace;
import io.branchly.domain.place.PlaceType;

/**
 * One GeoNames search result, not yet in the gazetteer.
 *
 * @param geonameId the place's GeoNames ID; import it with {@code POST /api/v1/places/geonames/{geonameId}}
 * @param name      its name
 * @param type      what kind of place it is, as best GeoNames' codes tell
 * @param formatted   the place with its region and country: "Andros, South Aegean, Greece"
 * @param matchedName the other name a historical search found the place by, such as "Erzsébetváros" for
 *                    Dumbrăveni, or {@code null} if it was found by its own name
 */
public record GeoNamesPlaceResponse(long geonameId, String name, PlaceType type, String formatted,
                                    String matchedName) {

    /**
     * Builds the response form of a directory place.
     *
     * @param place the directory place
     * @return the response DTO
     */
    static GeoNamesPlaceResponse from(DirectoryPlace place) {
        return new GeoNamesPlaceResponse(place.geonameId(), place.name(), place.type(), place.formatted(),
                place.matchedName());
    }

}
