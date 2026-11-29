package io.branchly.geonames;

import io.branchly.domain.place.DirectoryLookup;
import io.branchly.domain.place.DirectoryPlace;
import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.PlaceType;
import io.branchly.domain.port.PlaceDirectoryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Unit tests for {@link GeoNamesPlaceDirectory}, against a mocked GeoNames server.
 */
@Tag("geoNamesPlaceDirectoryTests")
class GeoNamesPlaceDirectoryTest {

    /** Where the mocked GeoNames lives. */
    private static final String BASE_URL = "https://geonames.test";

    /** Stands in for GeoNames; checks each request and sends a canned answer. */
    private MockRestServiceServer geonamesMock;

    /** The directory under test, made as the user {@code branchly}. */
    private GeoNamesPlaceDirectory directorySUT;

    /** The client builder the mock is bound to. */
    private RestClient.Builder builder;

    /**
     * Binds a fresh mock server to a fresh client.
     */
    @BeforeEach
    void setUp() {
        builder = RestClient.builder().baseUrl(BASE_URL);
        geonamesMock = MockRestServiceServer.bindTo(builder).build();
        directorySUT = new GeoNamesPlaceDirectory(builder.build(), "branchly");
    }

    /**
     * A search sends the query and username, maps each result's type, formats it with its region and
     * country, and drops features that aren't places, such as a mountain.
     */
    @Test
    void givenMixedResults_whenSearching_thenPlacesAreMappedAndOthersDropped() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/searchJSON")))
                .andExpect(queryParam("q", "andros"))
                .andExpect(queryParam("username", "branchly"))
                .andRespond(withSuccess("""
                        {"geonames": [
                          {"geonameId": 264155, "name": "Andros", "fcl": "T", "fcode": "ISL",
                           "adminName1": "South Aegean", "countryName": "Greece"},
                          {"geonameId": 264156, "name": "Andros", "fcl": "T", "fcode": "MT",
                           "adminName1": "South Aegean", "countryName": "Greece"},
                          {"geonameId": 264157, "name": "Andros", "fcl": "P", "fcode": "PPL", "population": 4000,
                           "adminName1": "South Aegean", "countryName": "Greece"}
                        ]}""", MediaType.APPLICATION_JSON));

        // When
        List<DirectoryPlace> found = directorySUT.search("andros");

        // Then
        assertEquals(List.of(
                new DirectoryPlace(264155L, "Andros", PlaceType.ISLAND, "Andros, South Aegean, Greece"),
                new DirectoryPlace(264157L, "Andros", PlaceType.TOWN, "Andros, South Aegean, Greece")), found);
        geonamesMock.verify();
    }

    /**
     * A historical search looks at every place class with all their names, and keeps former places such as
     * the Ottoman Empire, mapped like their present-day kinds.
     */
    @Test
    void givenFormerCountry_whenSearchingHistorical_thenItIsFoundByItsOwnName() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/searchJSON")))
                .andExpect(queryParam("q", "ottoman"))
                .andExpect(queryParam("featureClass", "A", "P", "L", "T"))
                .andExpect(queryParam("style", "FULL"))
                .andRespond(withSuccess("""
                        {"geonames": [
                          {"geonameId": 298795, "name": "Ottoman Empire", "fcl": "A", "fcode": "PCLH",
                           "alternateNames": [{"name": "Osmanisches Reich", "lang": "de"}]}
                        ]}""", MediaType.APPLICATION_JSON));

        // When
        List<DirectoryPlace> found = directorySUT.searchHistorical("ottoman");

        // Then
        assertEquals(List.of(new DirectoryPlace(298795L, "Ottoman Empire", PlaceType.COUNTRY, "Ottoman Empire")),
                found);
        geonamesMock.verify();
    }

    /**
     * A place found by one of its other names carries that name, ignoring accents and case, preferring
     * historic names, and skipping links that happen to contain the text; the rest stays present-day. Found
     * by its own name, it carries none.
     *
     * @param query    the text searched for
     * @param expected the name it was found by, or {@code null} for its own name
     */
    @ParameterizedTest(name = "Query [{0}]", quoteTextArguments = false)
    @CsvSource(delimiter = '|', textBlock = """
            Erzsébetváros   | Erzsébetváros
            erzsebetvaros   | Erzsébetváros
            Elisabeth       | Elisabethstadt
            Dumbrăveni      |
            """)
    void givenMatchOnAnotherName_whenSearchingHistorical_thenItCarriesThatName(String query, String expected) {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/searchJSON")))
                .andRespond(withSuccess("""
                        {"geonames": [
                          {"geonameId": 669135, "name": "Dumbrăveni", "fcl": "P", "fcode": "PPL",
                           "population": 7388, "adminName1": "Sibiu", "countryName": "Romania",
                           "alternateNames": [
                             {"name": "https://hu.wikipedia.org/wiki/Erzsébetváros_(Románia)", "lang": "link"},
                             {"name": "Elisabethstadt-Ost", "lang": "de"},
                             {"name": "Elisabethstadt", "lang": "de", "isHistoric": true},
                             {"name": "Erzsébetváros", "lang": "hu", "isHistoric": true}
                           ]}
                        ]}""", MediaType.APPLICATION_JSON));

        // When
        List<DirectoryPlace> found = directorySUT.searchHistorical(query);

        // Then
        assertEquals(List.of(new DirectoryPlace(669135L, "Dumbrăveni", PlaceType.TOWN, "Dumbrăveni, Sibiu, Romania",
                expected)), found);
    }

    /**
     * A lookup drops the Earth and the continent from the hierarchy, and keeps only the place's names in
     * real languages, without links, postal codes, historic names, or repeats.
     */
    @Test
    void givenHierarchyAndNames_whenLookingUp_thenChainAndLanguageNamesAreReturned() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/hierarchyJSON")))
                .andExpect(queryParam("geonameId", "264155"))
                .andRespond(withSuccess("""
                        {"geonames": [
                          {"geonameId": 6295630, "name": "Earth", "fcl": "L", "fcode": "AREA"},
                          {"geonameId": 6255148, "name": "Europe", "fcl": "L", "fcode": "CONT"},
                          {"geonameId": 390903, "name": "Greece", "fcl": "A", "fcode": "PCLI", "countryName": "Greece"},
                          {"geonameId": 6697808, "name": "South Aegean", "fcl": "A", "fcode": "ADM1",
                           "adminName1": "South Aegean", "countryName": "Greece"},
                          {"geonameId": 264155, "name": "Andros", "fcl": "T", "fcode": "ISL",
                           "adminName1": "South Aegean", "countryName": "Greece"}
                        ]}""", MediaType.APPLICATION_JSON));
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/getJSON")))
                .andExpect(queryParam("geonameId", "264155"))
                .andRespond(withSuccess("""
                        {"geonameId": 264155, "name": "Andros", "fcl": "T", "fcode": "ISL",
                         "alternateNames": [
                           {"name": "https://en.wikipedia.org/wiki/Andros", "lang": "link"},
                           {"name": "Άνδρος", "lang": "el"},
                           {"name": "Άνδρος", "lang": "el"},
                           {"name": "Andro", "lang": "it", "isHistoric": true},
                           {"name": "845 00", "lang": "post"},
                           {"name": "Andros"}
                         ]}""", MediaType.APPLICATION_JSON));

        // When
        DirectoryLookup lookup = directorySUT.lookup(264155L);

        // Then
        assertEquals(List.of(390903L, 6697808L, 264155L),
                lookup.chain().stream().map(DirectoryPlace::geonameId).toList());
        assertEquals(PlaceType.STATE, lookup.chain().get(1).type());
        assertEquals(List.of(new PlaceName("Άνδρος", "el", null)), lookup.alternateNames());
        geonamesMock.verify();
    }

    /**
     * GeoNames reports a refused request, such as an account without web services, as a status; its message
     * is passed on so the user knows what to fix.
     */
    @Test
    void givenRefusedRequest_whenSearching_thenPlaceDirectoryExceptionCarriesTheReason() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/searchJSON")))
                .andRespond(withSuccess("""
                        {"status": {"message": "user account not enabled to use the free webservice", "value": 10}}""",
                        MediaType.APPLICATION_JSON));

        // When
        var ex = assertThrows(PlaceDirectoryException.class, () -> directorySUT.search("andros"));

        // Then
        assertTrue(ex.getMessage().contains("user account not enabled"));
    }

    /**
     * A server error becomes a {@link PlaceDirectoryException}.
     */
    @Test
    void givenServerError_whenSearching_thenPlaceDirectoryExceptionIsThrown() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/searchJSON"))).andRespond(withServerError());

        // When / Then
        assertThrows(PlaceDirectoryException.class, () -> directorySUT.search("andros"));
    }

    /**
     * Without a username, nothing is sent, and the message says how to set it up.
     */
    @Test
    void givenNoUsername_whenSearching_thenPlaceDirectoryExceptionExplainsSetupWithoutCallingGeoNames() {
        // Given
        var unconfigured = new GeoNamesPlaceDirectory(builder.build(), " ");

        // When
        var ex = assertThrows(PlaceDirectoryException.class, () -> unconfigured.search("andros"));

        // Then
        assertTrue(ex.getMessage().contains("GEONAMES_USERNAME"));
        geonamesMock.verify();
    }

    /**
     * A lookup of an ID GeoNames doesn't know fails clearly instead of importing the wrong place.
     */
    @Test
    void givenEmptyHierarchy_whenLookingUp_thenPlaceDirectoryExceptionIsThrown() {
        // Given
        geonamesMock.expect(requestTo(startsWith(BASE_URL + "/hierarchyJSON")))
                .andRespond(withSuccess("{\"geonames\": []}", MediaType.APPLICATION_JSON));

        // When / Then
        assertThrows(PlaceDirectoryException.class, () -> directorySUT.lookup(1L));
    }

}
