package io.branchly.geonames;

import io.branchly.domain.place.PlaceType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link GeoNamesFeature}'s mapping of GeoNames codes to place types.
 */
@Tag("geoNamesFeatureTests")
class GeoNamesFeatureTest {

    /**
     * Each kind of searchable feature maps to its place type; a populated place's size picks city, town, or
     * village.
     *
     * @param featureClass the feature class
     * @param featureCode  the feature code
     * @param population   the population, or empty for unknown
     * @param expected     the place type
     */
    @ParameterizedTest(name = "{0}.{1} with population {2} is {3}")
    @CsvSource({
            "A, PCLI, , COUNTRY",
            "A, ADM1, , STATE",
            "A, ADM2, , COUNTY",
            "A, ADM3, , MUNICIPALITY",
            "A, ADM4, , DISTRICT",
            "A, ADMD, , OTHER",
            "T, ISL, , ISLAND",
            "L, RGN, , REGION",
            "P, PPLC, 3000000, CITY",
            "P, PPL, 150000, CITY",
            "P, PPLA2, , TOWN",
            "P, PPL, 4000, TOWN",
            "P, PPL, 300, VILLAGE",
            "P, PPL, , VILLAGE",
            "A, PRSH, , PARISH",
            "A, ZN, , OTHER",
            "A, PCLH, , COUNTRY",
            "A, ADM1H, , STATE",
            "L, RGNH, , REGION",
            "P, PPLQ, , VILLAGE",
    })
    void givenSearchableFeature_whenMapping_thenPlaceTypeMatches(String featureClass, String featureCode,
                                                                 Long population, PlaceType expected) {
        // Given: the parameters

        // When
        Optional<PlaceType> type = GeoNamesFeature.searchable(featureClass, featureCode, population);

        // Then
        assertEquals(Optional.of(expected), type);
    }

    /**
     * Mountains, continents, and other features that aren't places people live in aren't offered.
     *
     * @param featureClass the feature class
     * @param featureCode  the feature code
     */
    @ParameterizedTest(name = "{0}.{1} is not searchable")
    @CsvSource({"T, MT", "L, CONT", "H, LK"})
    void givenUnsearchableFeature_whenMapping_thenNoTypeIsGiven(String featureClass, String featureCode) {
        // Given: the parameters

        // When
        Optional<PlaceType> type = GeoNamesFeature.searchable(featureClass, featureCode, null);

        // Then
        assertEquals(Optional.empty(), type);
    }

    /**
     * In a hierarchy, the Earth and continents are dropped and anything else unknown becomes OTHER.
     */
    @Test
    void givenHierarchyLevels_whenMapping_thenEarthAndContinentsAreDroppedAndOthersKept() {
        // Given
        long earth = GeoNamesFeature.EARTH;

        // When
        Optional<PlaceType> earthType = GeoNamesFeature.inHierarchy(earth, "L", "AREA", null);
        Optional<PlaceType> continent = GeoNamesFeature.inHierarchy(6_255_148L, "L", "CONT", null);
        Optional<PlaceType> unusual = GeoNamesFeature.inHierarchy(42L, "S", "ADMF", null);

        // Then
        assertEquals(Optional.empty(), earthType);
        assertEquals(Optional.empty(), continent);
        assertEquals(Optional.of(PlaceType.OTHER), unusual);
    }

}
