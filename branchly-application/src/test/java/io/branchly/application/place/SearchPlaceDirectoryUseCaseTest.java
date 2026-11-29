package io.branchly.application.place;

import io.branchly.domain.place.*;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceRepository;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SearchPlaceDirectoryUseCase}, with place storage and the directory mocked.
 */
@Tag("searchPlaceDirectoryUseCaseTests")
class SearchPlaceDirectoryUseCaseTest extends BaseMockitoTest {

    /**
     * Mocked place storage.
     */
    @Mock
    private PlaceRepository placesMock;

    /**
     * Mocked outside directory.
     */
    @Mock
    private PlaceDirectory directoryMock;

    /**
     * The use case under test, built by Mockito from the mocks.
     */
    @InjectMocks
    private SearchPlaceDirectoryUseCase useCaseSUT;

    /**
     * Directory places already imported are left out, since the gazetteer search finds them.
     */
    @Test
    void givenOneMatchAlreadyImported_whenSearching_thenOnlyTheOtherMatchIsReturned() {
        // Given
        var androsIsland = new DirectoryPlace(264155L, "Andros", PlaceType.ISLAND, "Andros, South Aegean, Greece");
        var androsTown = new DirectoryPlace(264157L, "Andros", PlaceType.TOWN, "Andros, South Aegean, Greece");
        var imported = new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", null, null), null, null,
                264155L);
        when(placesMock.findAll()).thenReturn(List.of(imported));
        when(directoryMock.search("andros")).thenReturn(List.of(androsIsland, androsTown));

        // When
        List<DirectoryPlace> found = useCaseSUT.handle(" andros ", false);

        // Then
        assertEquals(List.of(androsTown), found);
    }

    /**
     * A historical search goes to the historical search, and nothing is left out, since historical places are
     * only offered as text.
     */
    @Test
    void givenHistoricalSearch_whenSearching_thenHistoricalMatchesAreReturnedUnfiltered() {
        // Given
        var ottoman = new DirectoryPlace(298795L, "Ottoman Empire", PlaceType.COUNTRY, "Ottoman Empire");
        when(directoryMock.searchHistorical("ottoman")).thenReturn(List.of(ottoman));

        // When
        List<DirectoryPlace> found = useCaseSUT.handle("ottoman", true);

        // Then
        assertEquals(List.of(ottoman), found);
        verifyNoInteractions(placesMock);
    }

    /**
     * A blank search is rejected without calling the directory, which charges per request.
     *
     * @param query null, empty, or whitespace only
     */
    @ParameterizedTest(name = "Query [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void givenBlankQuery_whenSearching_thenIllegalArgumentExceptionIsThrown(String query) {
        // Given: the parameter

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> useCaseSUT.handle(query, false));
        verifyNoInteractions(directoryMock);
    }

}
