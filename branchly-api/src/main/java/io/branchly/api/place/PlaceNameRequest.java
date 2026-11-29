package io.branchly.api.place;

import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.YearRange;

/**
 * JSON form of a place name in request bodies.
 *
 * @param name     the name
 * @param language a language tag such as {@code el}, or {@code null} if unknown
 * @param fromYear the first year the name was used, or {@code null}
 * @param toYear   the last year the name was used, or {@code null}
 */
public record PlaceNameRequest(String name, String language, Integer fromYear, Integer toYear) {

    /**
     * Converts the request to a domain name.
     *
     * @return the place name
     * @throws IllegalArgumentException if the name is blank, the language isn't a tag, or the years are reversed
     */
    PlaceName toDomain() {
        return new PlaceName(name, language, new YearRange(fromYear, toYear));
    }

}
