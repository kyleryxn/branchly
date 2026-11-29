package io.branchly.config;

import io.branchly.application.person.CreatePersonUseCase;
import io.branchly.application.person.ListPeopleUseCase;
import io.branchly.application.place.ImportPlaceUseCase;
import io.branchly.application.place.ListPlacesUseCase;
import io.branchly.application.place.SavePlaceUseCase;
import io.branchly.application.place.SearchPlaceDirectoryUseCase;
import io.branchly.application.relationship.AddParentChildUseCase;
import io.branchly.application.tree.CreateTreeUseCase;
import io.branchly.application.tree.GetTreeGraphUseCase;
import io.branchly.application.tree.GetTreeUseCase;
import io.branchly.domain.port.AncestryGraph;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceRepository;
import io.branchly.domain.port.RelationshipRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Registers the application module's use cases as Spring beans. */
@Configuration
class UseCaseConfiguration {

    /**
     * The clock use cases read the current time from. UTC keeps stored times independent of the
     * server's time zone.
     *
     * @return a UTC system clock
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Registers {@link CreateTreeUseCase}.
     *
     * @param trees tree storage adapter
     * @param clock source of the creation time
     * @return the use case
     */
    @Bean
    CreateTreeUseCase createTreeUseCase(FamilyTreeRepository trees, Clock clock) {
        return new CreateTreeUseCase(trees, clock);
    }

    /**
     * Registers {@link GetTreeUseCase}.
     *
     * @param trees tree storage adapter
     * @return the use case
     */
    @Bean
    GetTreeUseCase getTreeUseCase(FamilyTreeRepository trees) {
        return new GetTreeUseCase(trees);
    }

    /**
     * Registers {@link GetTreeGraphUseCase}.
     *
     * @param trees         tree storage adapter
     * @param people        person storage adapter
     * @param relationships relationship storage adapter
     * @return the use case
     */
    @Bean
    GetTreeGraphUseCase getTreeGraphUseCase(FamilyTreeRepository trees, PersonRepository people,
                                            RelationshipRepository relationships) {
        return new GetTreeGraphUseCase(trees, people, relationships);
    }

    /**
     * Registers {@link CreatePersonUseCase}.
     *
     * @param trees  tree storage adapter
     * @param people person storage adapter
     * @param places place storage adapter
     * @return the use case
     */
    @Bean
    CreatePersonUseCase createPersonUseCase(FamilyTreeRepository trees, PersonRepository people,
                                            PlaceRepository places) {
        return new CreatePersonUseCase(trees, people, places);
    }

    /**
     * Registers {@link ListPeopleUseCase}.
     *
     * @param trees  tree storage adapter
     * @param people person storage adapter
     * @return the use case
     */
    @Bean
    ListPeopleUseCase listPeopleUseCase(FamilyTreeRepository trees, PersonRepository people) {
        return new ListPeopleUseCase(trees, people);
    }

    /**
     * Registers {@link AddParentChildUseCase} as a bean, since the application module has no Spring
     * stereotypes. Spring still applies its {@code @Transactional} method.
     *
     * @param trees         tree storage adapter
     * @param people        person storage adapter
     * @param relationships relationship storage adapter
     * @param ancestry      ancestry query adapter
     * @return the use case
     */
    @Bean
    AddParentChildUseCase addParentChildUseCase(FamilyTreeRepository trees, PersonRepository people,
                                                RelationshipRepository relationships, AncestryGraph ancestry) {
        return new AddParentChildUseCase(trees, people, relationships, ancestry);
    }

    /**
     * Registers {@link SavePlaceUseCase}.
     *
     * @param places place storage adapter
     * @return the use case
     */
    @Bean
    SavePlaceUseCase savePlaceUseCase(PlaceRepository places) {
        return new SavePlaceUseCase(places);
    }

    /**
     * Registers {@link ListPlacesUseCase}.
     *
     * @param places place storage adapter
     * @return the use case
     */
    @Bean
    ListPlacesUseCase listPlacesUseCase(PlaceRepository places) {
        return new ListPlacesUseCase(places);
    }

    /**
     * Registers {@link SearchPlaceDirectoryUseCase}.
     *
     * @param places    place storage adapter
     * @param directory outside place directory (GeoNames)
     * @return the use case
     */
    @Bean
    SearchPlaceDirectoryUseCase searchPlaceDirectoryUseCase(PlaceRepository places, PlaceDirectory directory) {
        return new SearchPlaceDirectoryUseCase(places, directory);
    }

    /**
     * Registers {@link ImportPlaceUseCase}.
     *
     * @param places    place storage adapter
     * @param directory outside place directory (GeoNames)
     * @return the use case
     */
    @Bean
    ImportPlaceUseCase importPlaceUseCase(PlaceRepository places, PlaceDirectory directory) {
        return new ImportPlaceUseCase(places, directory);
    }

}
