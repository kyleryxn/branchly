package io.branchly.api.place;

import io.branchly.application.place.SavePlaceCommand;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceType;

import java.util.List;
import java.util.Objects;

/**
 * Request body for {@code POST /api/v1/places} and {@code PUT /api/v1/places/{placeId}}.
 *
 * @param type           what kind of place it is
 * @param primaryName    today's name; its years are ignored
 * @param alternateNames other names; may be left out
 * @param parents        the places that contained it; may be left out
 */
public record SavePlaceRequest(
        PlaceType type,
        PlaceNameRequest primaryName,
        List<PlaceNameRequest> alternateNames,
        List<PlaceParentRequest> parents
) {

    /**
     * Converts the request to a command.
     *
     * @param placeId the place to replace, or {@code null} to add a new one
     * @return the command
     * @throws IllegalArgumentException if a name or parent is invalid, or the primary name is missing
     */
    SavePlaceCommand toCommand(PlaceID placeId) {
        if (primaryName == null) {
            throw new IllegalArgumentException("A place needs a primary name");
        }

        return new SavePlaceCommand(
                placeId,
                type,
                primaryName.toDomain(),
                Objects.requireNonNullElse(alternateNames, List.<PlaceNameRequest>of()).stream()
                        .map(PlaceNameRequest::toDomain)
                        .toList(),
                Objects.requireNonNullElse(parents, List.<PlaceParentRequest>of()).stream()
                        .map(PlaceParentRequest::toDomain)
                        .toList());
    }

}
