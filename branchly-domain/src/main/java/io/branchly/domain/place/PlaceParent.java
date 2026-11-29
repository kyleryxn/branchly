package io.branchly.domain.place;

import java.util.Objects;

/**
 * A larger place that contained a {@link Place}, optionally only for certain years. Andros was in the
 * Ottoman Empire until 1832 and in Kyklades from 1833, so it has two parents with different years.
 *
 * @param parentId the containing place
 * @param years    when it contained the place; {@link YearRange#ALWAYS} if it always has
 */
public record PlaceParent(PlaceID parentId, YearRange years) {

    /**
     * Creates a parent link.
     *
     * @param parentId the containing place
     * @param years    when it contained the place, or {@code null} for always
     * @throws IllegalArgumentException if {@code parentId} is null
     */
    public PlaceParent {
        if (parentId == null) {
            throw new IllegalArgumentException("A parent place must be given");
        }

        years = Objects.requireNonNullElse(years, YearRange.ALWAYS);
    }

}
