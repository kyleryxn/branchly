package io.branchly.application.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.person.PersonName;
import io.branchly.domain.person.Sex;
import io.branchly.domain.tree.TreeID;

/**
 * Request to add a person to a tree.
 *
 * @param treeId       the tree the person joins
 * @param name         the person's name
 * @param sex          the recorded sex; {@link Sex#UNKNOWN} if not known
 * @param birthDate    the birth date, or {@code null} if unknown
 * @param birthPlace   where the person was born, linked or typed, or {@code null} if unknown
 * @param deathDate    the death date, or {@code null} if unknown or still living
 * @param deathPlace   where the person died, linked or typed, or {@code null} if unknown or still living
 */
public record CreatePersonCommand(
        TreeID treeId,
        PersonName name,
        Sex sex,
        PartialDate birthDate,
        EventPlace birthPlace,
        PartialDate deathDate,
        EventPlace deathPlace
) {
}
