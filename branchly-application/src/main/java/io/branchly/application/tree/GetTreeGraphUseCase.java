package io.branchly.application.tree;

import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.RelationshipRepository;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

/**
 * Loads a tree together with all of its people and relationships.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class GetTreeGraphUseCase {

    /** Tree storage. */
    private final FamilyTreeRepository trees;

    /** Person storage. */
    private final PersonRepository people;

    /** Relationship storage. */
    private final RelationshipRepository relationships;

    /**
     * Loads a tree's graph. The read-only transaction gives the three reads one consistent snapshot.
     *
     * @param treeID the tree's identifier
     * @return the tree, its people, and its relationships
     * @throws NoSuchElementException if the tree doesn't exist
     */
    @Transactional(readOnly = true)
    public TreeGraph handle(TreeID treeID) {
        FamilyTree tree = trees.findById(treeID)
                .orElseThrow(() -> new NoSuchElementException("Tree " + treeID.id() + " not found."));

        return new TreeGraph(tree, people.findByTree(treeID), relationships.findByTree(treeID));
    }

}
