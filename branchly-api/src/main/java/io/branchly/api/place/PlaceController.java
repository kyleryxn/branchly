package io.branchly.api.place;

import io.branchly.application.place.ImportPlaceUseCase;
import io.branchly.application.place.ListPlacesUseCase;
import io.branchly.application.place.SavePlaceUseCase;
import io.branchly.application.place.SearchPlaceDirectoryUseCase;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * REST endpoints for the gazetteer, which every tree shares.
 */
@RestController
@RequestMapping("/api/v1/places")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class PlaceController {

    /**
     * The use case that adds and replaces places.
     */
    private final SavePlaceUseCase savePlace;

    /**
     * The use case that loads every place.
     */
    private final ListPlacesUseCase listPlaces;

    /**
     * The use case that searches GeoNames.
     */
    private final SearchPlaceDirectoryUseCase searchDirectory;

    /**
     * The use case that imports a place from GeoNames.
     */
    private final ImportPlaceUseCase importPlace;

    /**
     * Lists places, optionally only those with a name containing some text.
     *
     * @param q text to search every name for, ignoring case and accents; leave out to list everything
     * @return the matching places, sorted by how they read today
     */
    @GetMapping
    public List<PlaceSummaryResponse> list(@RequestParam(required = false) String q) {
        Map<PlaceID, Place> places = listPlaces.handle();

        return places.values().stream()
                .filter(place -> place.matches(q))
                .map(place -> PlaceSummaryResponse.from(place, places))
                .sorted(Comparator.comparing(PlaceSummaryResponse::formatted, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Searches GeoNames for present-day places not yet in the gazetteer, or for a place as it was once called.
     *
     * @param q          the text to search for
     * @param historical {@code true} to search old names and former places too, showing each match under the name
     *                   that matched
     * @return the matches, best first
     */
    @GetMapping("/geonames")
    public List<GeoNamesPlaceResponse> searchGeoNames(@RequestParam String q,
                                                      @RequestParam(defaultValue = "false") boolean historical) {
        return searchDirectory.handle(q, historical).stream()
                .map(GeoNamesPlaceResponse::from)
                .toList();
    }

    /**
     * Imports a place from GeoNames, with the larger places it lies in, or finds it if it's already imported.
     *
     * @param geonameId the place's GeoNames ID, from the URL
     * @return the place in the gazetteer
     */
    @PostMapping("/geonames/{geonameId}")
    public PlaceDetailResponse importFromGeoNames(@PathVariable long geonameId) {
        Place imported = importPlace.handle(geonameId);

        return PlaceDetailResponse.from(imported, listPlaces.handle());
    }

    /**
     * Loads one place with all its names and parents.
     *
     * @param placeId the place, from the URL
     * @return the place's details
     * @throws NoSuchElementException if there's no such place
     */
    @GetMapping("/{placeId}")
    public PlaceDetailResponse get(@PathVariable UUID placeId) {
        Map<PlaceID, Place> places = listPlaces.handle();
        Place place = places.get(new PlaceID(placeId));

        if (place == null) {
            throw new NoSuchElementException("Place " + placeId + " not found.");
        }

        return PlaceDetailResponse.from(place, places);
    }

    /**
     * Adds a place.
     *
     * @param request the place's type, names, and parents
     * @return {@code 201 Created} with the new place and a {@code Location} header
     */
    @PostMapping
    public ResponseEntity<PlaceDetailResponse> create(@RequestBody SavePlaceRequest request) {
        Place saved = savePlace.handle(request.toCommand(null));

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.id().id())
                .toUri();

        return ResponseEntity.created(location).body(PlaceDetailResponse.from(saved, listPlaces.handle()));
    }

    /**
     * Replaces a place, including all of its names and parents.
     *
     * @param placeId the place, from the URL
     * @param request the place's new type, names, and parents
     * @return the saved place
     */
    @PutMapping("/{placeId}")
    public PlaceDetailResponse update(@PathVariable UUID placeId, @RequestBody SavePlaceRequest request) {
        Place saved = savePlace.handle(request.toCommand(new PlaceID(placeId)));

        return PlaceDetailResponse.from(saved, listPlaces.handle());
    }

}
