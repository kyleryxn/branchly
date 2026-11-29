package io.branchly.application.person;

import io.branchly.domain.person.LifeEvent;
import io.branchly.domain.person.PersonName;
import io.branchly.domain.person.Sex;
import io.branchly.domain.tree.TreeID;

/**
 * Request to add a person to a tree.
 *
 * @param treeId the tree the person joins
 * @param name   the person's name
 * @param sex    the recorded sex; {@link Sex#UNKNOWN} if not known
 * @param birth  when and where the person was born, or {@code null} if unknown
 * @param death  when and where the person died, or {@code null} if unknown or still living
 */
public record CreatePersonCommand(
        TreeID treeId,
        PersonName name,
        Sex sex,
        LifeEvent birth,
        LifeEvent death
) {
}