package io.branchly.application.place;

import io.branchly.domain.place.*;
import io.branchly.domain.port.PlaceRepository;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link SavePlaceUseCase}, with place storage mocked.
 */
@Tag("savePlaceUseCaseTests")
class SavePlaceUseCaseTest extends BaseMockitoTest {

    /**
     * Mocked place storage.
     */
    @Mock
    private PlaceRepository placesMock;

    /**
     * The use case under test, built by Mockito from the mock.
     */
    @InjectMocks
    private SavePlaceUseCase useCaseSUT;

    /** A country already in the gazetteer. */
    private final Place greece = new Place(PlaceID.newId(), PlaceType.COUNTRY, new PlaceName("Greece", "en", null),
            null, null);

    /** An island in {@link #greece}, already in the gazetteer. */
    private final Place andros = new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", "el", null),
            null, List.of(new PlaceParent(greece.id(), null)));

    /**
     * A command without an ID adds a new place with a fresh ID.
     */
    @Test
    void givenNewPlaceWithKnownParent_whenSaving_thenPlaceIsSavedWithNewId() {
        // Given
        when(placesMock.findAll()).thenReturn(List.of(greece, andros));
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));
        var command = new SavePlaceCommand(null, PlaceType.VILLAGE, new PlaceName("Menites", "el", null), null,
                List.of(new PlaceParent(andros.id(), null)));

        // When
        Place saved = useCaseSUT.handle(command);

        // Then
        assertNotNull(saved.id());
        assertNotEquals(andros.id(), saved.id());
        assertEquals("Menites", saved.primaryName().name());
        verify(placesMock).save(saved);
    }

    /**
     * A command with an ID replaces that place, keeping its ID.
     */
    @Test
    void givenExistingPlace_whenSaving_thenPlaceIsReplacedUnderSameId() {
        // Given
        when(placesMock.findAll()).thenReturn(List.of(greece, andros));
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));
        var command = new SavePlaceCommand(andros.id(), PlaceType.ISLAND, new PlaceName("Andros", "el", null),
                List.of(new PlaceName("Andro", "it", null)), List.of(new PlaceParent(greece.id(), null)));

        // When
        Place saved = useCaseSUT.handle(command);

        // Then
        assertEquals(andros.id(), saved.id());
        assertEquals("Andro", saved.alternateNames().getFirst().name());
    }

    /**
     * Replacing a place that doesn't exist is reported as not found.
     */
    @Test
    void givenUnknownPlaceId_whenSaving_thenNoSuchElementExceptionIsThrown() {
        // Given
        when(placesMock.findAll()).thenReturn(List.of(greece));
        var command = new SavePlaceCommand(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", "el", null),
                null, null);

        // When / Then
        assertThrows(NoSuchElementException.class, () -> useCaseSUT.handle(command));
        verify(placesMock, never()).save(any());
    }

    /**
     * A parent must already be in the gazetteer.
     */
    @Test
    void givenUnknownParent_whenSaving_thenIllegalArgumentExceptionIsThrown() {
        // Given
        when(placesMock.findAll()).thenReturn(List.of(greece));
        var command = new SavePlaceCommand(null, PlaceType.ISLAND, new PlaceName("Andros", "el", null), null,
                List.of(new PlaceParent(PlaceID.newId(), null)));

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> useCaseSUT.handle(command));
        verify(placesMock, never()).save(any());
    }

    /**
     * Making Greece part of Andros, which is already part of Greece, would close a cycle.
     */
    @Test
    void givenParentInsideThePlace_whenSaving_thenPlaceCycleExceptionIsThrown() {
        // Given
        when(placesMock.findAll()).thenReturn(List.of(greece, andros));
        var command = new SavePlaceCommand(greece.id(), PlaceType.COUNTRY, new PlaceName("Greece", "en", null),
                null, List.of(new PlaceParent(andros.id(), null)));

        // When / Then
        assertThrows(PlaceCycleException.class, () -> useCaseSUT.handle(command));
        verify(placesMock, never()).save(any());
    }


    /**
     * Editing a place imported from GeoNames keeps it linked, so it isn't imported again.
     */
    @Test
    void givenImportedPlace_whenReplacing_thenGeonameIdIsKept() {
        // Given
        var imported = new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", null, null), null,
                List.of(new PlaceParent(greece.id(), null)), 264155L);
        when(placesMock.findAll()).thenReturn(List.of(greece, imported));
        when(placesMock.save(any(Place.class))).thenAnswer(call -> call.getArgument(0));
        var command = new SavePlaceCommand(imported.id(), PlaceType.ISLAND, new PlaceName("Andros", "el", null),
                null, List.of(new PlaceParent(greece.id(), null)));

        // When
        Place saved = useCaseSUT.handle(command);

        // Then
        assertEquals(264155L, saved.geonameId());
    }

}
