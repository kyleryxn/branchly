package io.branchly.application.person;

import io.branchly.domain.person.*;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.PlaceType;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.PlaceRepository;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CreatePersonUseCase}'s place checks, with its three ports mocked.
 */
@Tag("createPersonUseCaseTests")
class CreatePersonUseCaseTest extends BaseMockitoTest {

    /**
     * Mocked tree lookup.
     */
    @Mock
    private FamilyTreeRepository treesMock;

    /**
     * Mocked person storage.
     */
    @Mock
    private PersonRepository peopleMock;

    /**
     * Mocked place lookup.
     */
    @Mock
    private PlaceRepository placesMock;

    /**
     * The use case under test, built by Mockito from the three mocks.
     */
    @InjectMocks
    private CreatePersonUseCase useCaseSUT;

    /** The tree every test adds to. */
    private final TreeID treeId = TreeID.newId();

    /** A place in the gazetteer. */
    private final Place andros = new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", "el", null),
            null, null);

    /**
     * Known places are checked and saved on the person.
     */
    @Test
    void givenKnownPlaces_whenCreatingPerson_thenPlacesAreSaved() {
        // Given
        givenTreeExists();
        when(placesMock.findById(andros.id())).thenReturn(Optional.of(andros));
        when(peopleMock.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));

        // When
        Person saved = useCaseSUT.handle(command(EventPlace.linked(andros.id()), EventPlace.linked(andros.id())));

        // Then
        assertEquals(EventPlace.linked(andros.id()), saved.birth().place());
        assertEquals(EventPlace.linked(andros.id()), saved.death().place());
    }

    /**
     * Typed places aren't in the gazetteer, so they're saved as typed without a lookup.
     */
    @Test
    void givenTypedPlaces_whenCreatingPerson_thenTextIsSavedWithoutLookup() {
        // Given
        givenTreeExists();
        when(peopleMock.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));
        var birth = EventPlace.typed("Menites, Andros");
        var death = EventPlace.typed("Hermannstadt");

        // When
        Person saved = useCaseSUT.handle(command(birth, death));

        // Then
        assertEquals(birth, saved.birth().place());
        assertEquals(death, saved.death().place());
        verifyNoInteractions(placesMock);
    }

    /**
     * Unknown places are fine and aren't looked up.
     */
    @Test
    void givenNoPlaces_whenCreatingPerson_thenNoPlaceIsLookedUp() {
        // Given
        givenTreeExists();
        when(peopleMock.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));

        // When
        useCaseSUT.handle(command(null, null));

        // Then
        verifyNoInteractions(placesMock);
    }

    /**
     * A place ID that isn't in the gazetteer is rejected before saving.
     */
    @Test
    void givenUnknownBirthPlace_whenCreatingPerson_thenIllegalArgumentExceptionIsThrown() {
        // Given
        givenTreeExists();
        var unknown = PlaceID.newId();
        when(placesMock.findById(unknown)).thenReturn(Optional.empty());

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> useCaseSUT.handle(command(EventPlace.linked(unknown), null)));
        verify(peopleMock, never()).save(any());
    }

    /**
     * Stubs the tree lookup so the test tree exists.
     */
    private void givenTreeExists() {
        var tree = new FamilyTree(treeId, "Test tree", null, Instant.parse("2026-01-01T00:00:00Z"));
        when(treesMock.findById(treeId)).thenReturn(Optional.of(tree));
    }

    /**
     * Builds a command for a person with only a given name and the given places.
     *
     * @param birthPlace the birth place, or {@code null}
     * @param deathPlace the death place, or {@code null}
     * @return the command, with no dates
     */
    private CreatePersonCommand command(EventPlace birthPlace, EventPlace deathPlace) {
        return new CreatePersonCommand(treeId, new PersonName("Alex", null), Sex.UNKNOWN,
                new LifeEvent(null, birthPlace), new LifeEvent(null, deathPlace));
    }

}
