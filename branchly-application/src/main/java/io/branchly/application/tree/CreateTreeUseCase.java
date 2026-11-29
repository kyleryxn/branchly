package io.branchly.application.tree;

import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.temporal.ChronoUnit;

/**
 * Creates a new, empty family tree.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class CreateTreeUseCase {

    /** Tree storage. */
    private final FamilyTreeRepository trees;

    /** Source of the creation time; a fixed clock in tests. */
    private final Clock clock;

    /**
     * Creates a tree with a new ID and saves it.
     *
     * <p>The creation time is truncated to microseconds, the precision PostgreSQL's {@code timestamptz}
     * stores, so the returned tree matches what a later read returns.
     *
     * @param command the tree's name and description
     * @return the saved tree
     * @throws IllegalArgumentException if the name is null or blank
     */
    @Transactional
    public FamilyTree handle(CreateTreeCommand command) {
        FamilyTree tree = new FamilyTree(
                TreeID.newId(),
                command.name(),
                command.description(),
                clock.instant().truncatedTo(ChronoUnit.MICROS));

        return trees.save(tree);
    }

}
