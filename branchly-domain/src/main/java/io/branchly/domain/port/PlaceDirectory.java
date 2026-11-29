package io.branchly.domain.port;

import io.branchly.domain.place.DirectoryLookup;
import io.branchly.domain.place.DirectoryPlace;

import java.util.List;

/**
 * An outside directory of places, such as GeoNames, that places can be imported from. Defined in the domain
 * and implemented by the {@code branchly-geonames} module.
 */
public interface PlaceDirectory {

    /**
     * Searches the directory by name.
     *
     * @param query the text to search for
     * @return the best matches, best first; empty if nothing matches
     * @throws PlaceDirectoryException if the directory can't be reached or isn't set up
     */
    List<DirectoryPlace> search(String query);

    /**
     * Searches the directory for a place as it was once called: by any of its names, old or current, and
     * including former places such as the Ottoman Empire. A place found by another of its names, such as
     * Dumbrăveni by its old Hungarian name "Erzsébetváros", carries that name as
     * {@link DirectoryPlace#matchedName()}; its other fields stay present-day.
     *
     * @param query the text to search for
     * @return the best matches, best first; empty if nothing matches
     * @throws PlaceDirectoryException if the directory can't be reached or isn't set up
     */
    List<DirectoryPlace> searchHistorical(String query);

    /**
     * Loads one place with its larger places and other names.
     *
     * @param geonameId the place's ID in the directory
     * @return the place, its chain of larger places, and its other names
     * @throws PlaceDirectoryException if the directory can't be reached, isn't set up, or has no such place
     */
    DirectoryLookup lookup(long geonameId);

}
