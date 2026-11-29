package io.branchly.geonames;

import io.branchly.domain.place.PlaceType;

import java.util.Optional;

/**
 * Maps GeoNames feature codes onto {@link PlaceType}s. GeoNames codes say what a feature is, such as
 * {@code ADM1} for a first-level division or {@code ISL} for an island; see
 * <a href="https://www.geonames.org/export/codes.html">the code list</a>. Countries divide themselves
 * differently, so the mapping is a best guess the user can change on the Places page. A historical feature
 * maps like its present-day kind: {@code PCLH}, a former country, is still a country.
 */
final class GeoNamesFeature {

    /** GeoNames' ID for the Earth, which sits at the top of every hierarchy. */
    static final long EARTH = 6_295_630L;

    /** A populated place with at least this many people is a city. */
    private static final long CITY_POPULATION = 100_000L;

    /** A populated place with at least this many people is a town; fewer, a village. */
    private static final long TOWN_POPULATION = 2_000L;

    /** Not instantiable; all methods are static. */
    private GeoNamesFeature() {
    }

    /**
     * Gets the place type of a feature that's worth offering in a search: countries, divisions, populated
     * places, regions, and islands.
     *
     * @param featureClass the one-letter class, such as {@code A} or {@code P}
     * @param featureCode  the code, such as {@code ADM1} or {@code PPL}
     * @param population   the population, or {@code null} if unknown
     * @return the place type, or empty for anything else, such as a mountain or a continent
     */
    static Optional<PlaceType> searchable(String featureClass, String featureCode, Long population) {
        String code = featureCode == null ? "" : featureCode;
        String kind = featureClass == null ? "" : featureClass;

        if (code.equals("CONT")) {
            return Optional.empty();
        }

        if (code.startsWith("PCL") || code.equals("TERR")) {
            return Optional.of(PlaceType.COUNTRY);
        }

        if (code.startsWith("ADM1")) {
            return Optional.of(PlaceType.STATE);
        }

        if (code.startsWith("ADM2")) {
            return Optional.of(PlaceType.COUNTY);
        }

        if (code.startsWith("ADM3")) {
            return Optional.of(PlaceType.MUNICIPALITY);
        }

        if (code.startsWith("ADM4") || code.startsWith("ADM5")) {
            return Optional.of(PlaceType.DISTRICT);
        }

        if (code.equals("PRSH")) {
            return Optional.of(PlaceType.PARISH);
        }

        if (code.startsWith("ISL")) {
            return Optional.of(PlaceType.ISLAND);
        }

        if (code.startsWith("RGN")) {
            return Optional.of(PlaceType.REGION);
        }

        if (code.startsWith("PPL")) {
            return Optional.of(settlement(code, population));
        }

        if (kind.equals("A")) {
            return Optional.of(PlaceType.OTHER);
        }

        return Optional.empty();
    }

    /**
     * Gets the place type of a feature in a hierarchy. Every level is kept, so a feature with no better type
     * is {@link PlaceType#OTHER}, but the Earth and continents are left out.
     *
     * @param geonameId    the feature's ID
     * @param featureClass the one-letter class
     * @param featureCode  the code
     * @param population   the population, or {@code null} if unknown
     * @return the place type, or empty for the Earth or a continent
     */
    static Optional<PlaceType> inHierarchy(long geonameId, String featureClass, String featureCode, Long population) {
        if (geonameId == EARTH || "CONT".equals(featureCode)) {
            return Optional.empty();
        }

        return Optional.of(searchable(featureClass, featureCode, population).orElse(PlaceType.OTHER));
    }

    /**
     * Tells a city from a town or village. A capital or a division's seat is a city or town; otherwise the
     * population decides, and an unknown population counts as a village.
     *
     * @param code       the populated-place code, such as {@code PPLC} or {@code PPL}
     * @param population the population, or {@code null} if unknown
     * @return {@link PlaceType#CITY}, {@link PlaceType#TOWN}, or {@link PlaceType#VILLAGE}
     */
    private static PlaceType settlement(String code, Long population) {
        long people = population == null ? 0 : population;

        if (code.equals("PPLC") || code.equals("PPLA") || people >= CITY_POPULATION) {
            return PlaceType.CITY;
        }

        if (code.startsWith("PPLA") || people >= TOWN_POPULATION) {
            return PlaceType.TOWN;
        }

        return PlaceType.VILLAGE;
    }

}
