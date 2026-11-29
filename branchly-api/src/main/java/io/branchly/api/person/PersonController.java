package io.branchly.api.person;

import io.branchly.application.person.CreatePersonCommand;
import io.branchly.application.person.CreatePersonUseCase;
import io.branchly.application.person.ListPeopleUseCase;
import io.branchly.application.place.ListPlacesUseCase;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonName;
import io.branchly.domain.person.EventPlace;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for the people within a tree. Lives in {@code api.person} so it can call the
 * package-private {@code sexOrUnknown()} and {@code PartialDateRequest.toDomain()}.
 */
@RestController
@RequestMapping("/api/v1/trees/{treeId}/people")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class PersonController {

    /**
     * The use case that adds people.
     */
    private final CreatePersonUseCase createPerson;

    /**
     * The use case that lists a tree's people.
     */
    private final ListPeopleUseCase listPeople;

    /**
     * The use case that loads the gazetteer, to format people's places.
     */
    private final ListPlacesUseCase listPlaces;

    /**
     * Adds a person to a tree.
     *
     * @param treeId  the tree, from the URL
     * @param request the person's name, sex, and life dates and places
     * @return {@code 201 Created} with the new person and a {@code Location} header
     */
    @PostMapping
    public ResponseEntity<PersonResponse> create(@PathVariable UUID treeId, @RequestBody CreatePersonRequest request) {
        Person saved = createPerson.handle(new CreatePersonCommand(
                new TreeID(treeId),
                new PersonName(request.givenName(), request.surname()),
                request.sexOrUnknown(),
                toDomain(request.birthDate()),
                toEventPlace(request.birthPlaceId(), request.birthPlaceText(), request.birthPlaceRecorded()),
                toDomain(request.deathDate()),
                toEventPlace(request.deathPlaceId(), request.deathPlaceText(), request.deathPlaceRecorded())
        ));

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.personID().id())
                .toUri();

        return ResponseEntity.created(location).body(PersonResponse.from(saved, listPlaces.handle()));
    }

    /**
     * Lists the people in a tree.
     *
     * @param treeId the tree, from the URL
     * @return the tree's people, in no particular order
     */
    @GetMapping
    public List<PersonResponse> list(@PathVariable UUID treeId) {
        Map<PlaceID, Place> places = listPlaces.handle();

        return listPeople.handle(new TreeID(treeId)).stream()
                .map(person -> PersonResponse.from(person, places))
                .toList();
    }

    /**
     * Converts an optional request date to a domain date.
     *
     * @param date the request date, or {@code null}
     * @return the domain date, or {@code null} if {@code date} is null
     */
    private static PartialDate toDomain(PartialDateRequest date) {
        if (date == null) {
            return null;
        }

        return date.toDomain();
    }

    /**
     * Turns a request's place fields into an event place. Blank text counts as none.
     *
     * @param id       the present-day place's UUID, or {@code null}
     * @param text     the present-day place as typed, or {@code null}
     * @param recorded the place as recorded at the time, or {@code null}
     * @return the event place, or {@code null} if nothing was sent
     * @throws IllegalArgumentException if both an ID and typed text were sent, or some text is too long
     */
    private static EventPlace toEventPlace(UUID id, String text, String recorded) {
        String typed = blankToNull(text);
        String asRecorded = blankToNull(recorded);

        if (id == null && typed == null && asRecorded == null) {
            return null;
        }

        return new EventPlace(id == null ? null : new PlaceID(id), typed, asRecorded);
    }

    /**
     * Treats blank text as missing.
     *
     * @param text the text, or {@code null}
     * @return the text, or {@code null} if it's blank
     */
    private static String blankToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        return text;
    }

}
