package io.branchly.application.place;

import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.PlaceParent;
import io.branchly.domain.place.PlaceType;

import java.util.List;

/**
 * Request to add a place to the gazetteer, or to replace one that's there.
 *
 * @param placeId        the place to replace, or {@code null} to add a new one
 * @param type           what kind of place it is
 * @param primaryName    the name it goes by today
 * @param alternateNames other names, in other languages or from other years
 * @param parents        the places that contained it, with their years
 */
public record SavePlaceCommand(
        PlaceID placeId,
        PlaceType type,
        PlaceName primaryName,
        List<PlaceName> alternateNames,
        List<PlaceParent> parents
) {
}
