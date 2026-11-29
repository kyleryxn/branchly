package io.branchly.application.place;

import io.branchly.domain.place.*;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceRepository;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ImportPlaceUseCase}, with place storage and the directory mocked.
 */
@Tag("importPlaceUseCaseTests")
class ImportPlaceUseCaseTest extends BaseMockitoTest {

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
    private ImportPlaceUseCase useCaseSUT;

    /** Greece in GeoNames. */
    private final DirectoryPlace greece = new DirectoryPlace(390903L, "Greece", PlaceType.COUNTRY, "Greece");

    /** The South Aegean region in GeoNames. */
    private final DirectoryPlace southAegean = new DirectoryPlace(6697808L, "South Aegean", PlaceType.STATE,
            "South Aegean, Greece");

    /** Andros island in GeoNames. */
    private final DirectoryPlace andros = new DirectoryPlace(264155L, "Andros", PlaceType.ISLAND,
            "Andros, South Aegean, Greece");

    /** The lookup for {@link #andros}, with its chain and other names. */
    private final DirectoryLookup androsLookup = new DirectoryLookup(List.of(greece, southAegean, andros),
            List.of(new PlaceName("Άνδρος", "el", null), new PlaceName("Andros", "de", null)));

    /**
     * A place already imported comes back as is, without asking the directory.
     */
    @Test
    void givenPlaceAlreadyImported_whenImporting_thenExistingPlaceIsReturned() {
        // Given
        var existing = new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", null, null), null, null,
                264155L);
        when(placesMock.findByGeonameId(264155L)).thenReturn(Optional.of(existing));

        // When
        Place place = useCaseSUT.handle(264155L);

        // Then
        assertSame(existing, place);
        verifyNoInteractions(directoryMock);
        verify(placesMock, never()).save(any());
    }

    /**
     * Into an empty gazetteer, the whole chain is added, each level inside the one above, and only the place
     * itself gets its other names, minus the one that repeats its name.
     */
    @Test
    void givenEmptyGazetteer_whenImporting_thenWholeChainIsAddedTopDown() {
        // Given
        when(placesMock.findByGeonameId(anyLong())).thenReturn(Optional.empty());
        when(directoryMock.lookup(264155L)).thenReturn(androsLookup);
        when(placesMock.findAll()).thenReturn(List.of());
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));

        // When
        Place place = useCaseSUT.handle(264155L);

        // Then
        var saved = ArgumentCaptor.forClass(Place.class);
        verify(placesMock, times(3)).save(saved.capture());
        Place savedGreece = saved.getAllValues().get(0);
        Place savedRegion = saved.getAllValues().get(1);

        assertEquals(390903L, savedGreece.geonameId());
        assertEquals(List.of(), savedGreece.parents());
        assertEquals(List.of(), savedGreece.alternateNames());
        assertEquals(savedGreece.id(), savedRegion.parentAt(null).orElseThrow());
        assertEquals(savedRegion.id(), place.parentAt(null).orElseThrow());
        assertEquals(264155L, place.geonameId());
        assertEquals(PlaceType.ISLAND, place.type());
        assertEquals(List.of(new PlaceName("Άνδρος", "el", null)), place.alternateNames());
    }

    /**
     * Levels already imported are reused, so importing a second place in Greece only adds what's new.
     */
    @Test
    void givenUpperLevelsAlreadyImported_whenImporting_thenOnlyThePlaceIsAdded() {
        // Given
        var importedGreece = new Place(PlaceID.newId(), PlaceType.COUNTRY, new PlaceName("Greece", null, null),
                null, null, 390903L);
        var importedRegion = new Place(PlaceID.newId(), PlaceType.STATE, new PlaceName("South Aegean", null, null),
                null, List.of(new PlaceParent(importedGreece.id(), null)), 6697808L);
        when(placesMock.findByGeonameId(anyLong())).thenReturn(Optional.empty());
        when(placesMock.findByGeonameId(390903L)).thenReturn(Optional.of(importedGreece));
        when(placesMock.findByGeonameId(6697808L)).thenReturn(Optional.of(importedRegion));
        when(directoryMock.lookup(264155L)).thenReturn(androsLookup);
        when(placesMock.findAll()).thenReturn(List.of(importedGreece, importedRegion));
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));

        // When
        Place place = useCaseSUT.handle(264155L);

        // Then
        verify(placesMock, times(1)).save(any(Place.class));
        assertEquals(importedRegion.id(), place.parentAt(null).orElseThrow());
    }

    /**
     * A hand-entered place with the same name and type in the same spot is linked rather than duplicated,
     * keeping everything the user entered.
     */
    @Test
    void givenHandEnteredCountry_whenImporting_thenItIsLinkedNotDuplicated() {
        // Given
        var handEntered = new Place(PlaceID.newId(), PlaceType.COUNTRY, new PlaceName("greece", "en", null),
                List.of(new PlaceName("Ελλάδα", "el", null)), null);
        when(placesMock.findByGeonameId(anyLong())).thenReturn(Optional.empty());
        when(directoryMock.lookup(264155L)).thenReturn(androsLookup);
        when(placesMock.findAll()).thenReturn(List.of(handEntered));
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));

        // When
        useCaseSUT.handle(264155L);

        // Then
        verify(placesMock).save(handEntered.withGeonameId(390903L));
        verify(placesMock, times(3)).save(any(Place.class));
    }

}
