package io.branchly.domain.place;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Helpers that walk the place hierarchy: formatting a place for people to read, and checking for cycles.
 */
public final class PlaceUtil {

    /** What goes between two levels of a formatted place. */
    public static final String SEPARATOR = ", ";

    /**
     * Not instantiable: every member is static.
     */
    private PlaceUtil() {
    }

    /**
     * Formats a place smallest first, walking up its parents as they were in a given year. With Andros in
     * Kyklades from 1833 and in the Ottoman Empire before, {@code year} 1890 gives
     * {@code "Andros, Kyklades, Greece"} and 1820 gives {@code "Andros, Ottoman Empire"}.
     *
     * <p>Each level uses its name for that year (see {@link Place#nameAt}). The walk stops at a place with
     * no parent for that year, a parent missing from {@code places}, or a place it has already visited.
     *
     * @param place  the place, or {@code null} if unknown
     * @param year   the year, or {@code null} for today
     * @param places every place, by ID, to look parents up in
     * @return the formatted place, or an empty string if {@code place} is null
     */
    public static String format(Place place, Integer year, Map<PlaceID, Place> places) {
        if (place == null) {
            return "";
        }

        List<String> levels = new ArrayList<>();
        Set<PlaceID> visited = new HashSet<>();
        Place current = place;

        while (current != null && visited.add(current.id())) {
            levels.add(current.nameAt(year));
            current = current.parentAt(year).map(places::get).orElse(null);
        }

        return String.join(SEPARATOR, levels);
    }

    /**
     * Formats a place as it was in an event's year, but only when that differs from today's form, so a
     * caller can show "then … (now …)" without repeating itself.
     *
     * @param place  the place, or {@code null} if unknown
     * @param year   the event's year, or {@code null} if unknown
     * @param places every place, by ID
     * @return the place as it was in {@code year}, or {@code null} if the year is unknown or nothing changed
     */
    public static String formatHistorical(Place place, Integer year, Map<PlaceID, Place> places) {
        if (place == null || year == null) {
            return null;
        }

        String then = format(place, year, places);

        if (then.equals(format(place, null, places))) {
            return null;
        }

        return then;
    }

    /**
     * Checks whether one place lies inside another through any parent link, in any year.
     *
     * <p>Used before saving a parent link: if the proposed parent already lies inside the place, the link
     * would make the place contain itself.
     *
     * @param placeId    the place to start from
     * @param ancestorId the place to look for above it
     * @param places     every place, by ID
     * @return {@code true} if {@code ancestorId} is {@code placeId} or above it
     */
    public static boolean isWithin(PlaceID placeId, PlaceID ancestorId, Map<PlaceID, Place> places) {
        Deque<PlaceID> toVisit = new ArrayDeque<>(List.of(placeId));
        Set<PlaceID> visited = new HashSet<>();

        while (!toVisit.isEmpty()) {
            PlaceID next = toVisit.pop();

            if (next.equals(ancestorId)) {
                return true;
            }

            Place place = places.get(next);

            if (visited.add(next) && place != null) {
                place.parents().forEach(parent -> toVisit.push(parent.parentId()));
            }
        }

        return false;
    }

}
