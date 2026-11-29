package io.branchly.application.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.LifeEvent;
import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

/**
 * Adds a new person record to an existing tree.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class CreatePersonUseCase {

    /** Tree lookup, to check the tree exists. */
    private final FamilyTreeRepository trees;

    /** Person storage. */
    private final PersonRepository people;

    /** Place lookup, to check the birth and death places exist. */
    private final PlaceRepository places;

    /**
     * Creates a person with a new ID in the given tree and saves them.
     *
     * <p>The tree and places are checked first, so a missing one gets a clear message instead of a
     * foreign-key violation.
     *
     * @param command the tree and the person's details
     * @return the saved person
     * @throws NoSuchElementException   if the tree doesn't exist
     * @throws IllegalArgumentException if a place doesn't exist, or birth is definitely after death
     */
    @Transactional
    public Person handle(CreatePersonCommand command) {
        if (trees.findById(command.treeId()).isEmpty()) {
            throw new NoSuchElementException("Tree " + command.treeId().id() + " not found.");
        }

        requirePlaceExists(command.birth());
        requirePlaceExists(command.death());

        Person person = new Person(
                PersonID.newId(),
                command.treeId(),
                command.name(),
                command.sex(),
                command.birth(),
                command.death());

        return people.save(person);
    }

    /**
     * Checks that an event's linked place exists. Typed and recorded places aren't in the gazetteer, so
     * there's nothing to check for them.
     *
     * @param event the event, or {@code null} if unknown
     * @throws IllegalArgumentException if the place is linked but no such place exists
     */
    private void requirePlaceExists(LifeEvent event) {
        EventPlace place = LifeEvent.orUnknown(event).place();

        if (place == null || !place.isLinked()) {
            return;
        }

        if (places.findById(place.placeId()).isEmpty()) {
            throw new IllegalArgumentException("Place " + place.placeId().id() + " not found.");
        }
    }

}