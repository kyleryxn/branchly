package io.branchly.persistence.tree;

import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * {@link io.branchly.domain.port.FamilyTreeRepository} backed by Spring Data JPA. Converts between domain and entity at the boundary.
 */
@Repository
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class FamilyTreeRepositoryAdapter implements io.branchly.domain.port.FamilyTreeRepository {

    /**
     * Spring Data repository for {@code family_tree} rows.
     */
    private final FamilyTreeJpaRepository jpa;

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<FamilyTree> findById(TreeID treeID) {
        return jpa.findById(treeID.id()).map(FamilyTreeJpaEntity::toDomain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public FamilyTree save(FamilyTree tree) {
        return jpa.save(FamilyTreeJpaEntity.fromDomain(tree)).toDomain();
    }

    /**
     * {@inheritDoc}
     *
     * <p>The database's {@code ON DELETE CASCADE} removes the tree's people and relationships.
     */
    @Override
    public void delete(TreeID treeID) {
        jpa.deleteById(treeID.id());
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code MANDATORY} fails fast if no transaction is active. A row lock only lasts until the transaction
     * commits, so locking outside the caller's transaction would release it immediately.
     */
    @Override
    public Optional<FamilyTree> lockForUpdate(TreeID treeID) {
        return jpa.lockById(treeID.id()).map(FamilyTreeJpaEntity::toDomain);
    }

}
