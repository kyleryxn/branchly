package io.branchly.domain.place;

import java.util.List;

/**
 * Everything needed to import one place from an outside directory: the place and the larger places it lies
 * in, and the place's other names.
 *
 * @param chain          the place and its larger places, largest first, so the place itself comes last;
 *                       continents and the Earth are left out
 * @param alternateNames the place's names in other languages; none of them have years
 */
public record DirectoryLookup(List<DirectoryPlace> chain, List<PlaceName> alternateNames) {

    /**
     * Copies the lists and checks the chain isn't empty.
     *
     * @throws IllegalArgumentException if the chain is missing or empty
     */
    public DirectoryLookup {
        if (chain == null || chain.isEmpty()) {
            throw new IllegalArgumentException("A directory lookup needs at least the place itself");
        }

        chain = List.copyOf(chain);
        alternateNames = alternateNames == null ? List.of() : List.copyOf(alternateNames);
    }

    /** {@return the place that was looked up: the last in the chain} */
    public DirectoryPlace place() {
        return chain.getLast();
    }

}
