package io.branchly.application.tree;

import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

/**
 * Loads one family tree.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class GetTreeUseCase {

    /** Tree storage. */
    private final FamilyTreeRepository trees;

    /**
     * Loads a tree by its ID.
     *
     * @param treeID the tree's identifier
     * @return the tree
     * @throws NoSuchElementException if the tree doesn't exist
     */
    @Transactional(readOnly = true)
    public FamilyTree handle(TreeID treeID) {
        return trees.findById(treeID)
                .orElseThrow(() -> new NoSuchElementException("Tree " + treeID.id() + " not found."));
    }

}
