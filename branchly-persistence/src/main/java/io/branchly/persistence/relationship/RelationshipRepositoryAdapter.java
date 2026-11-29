package io.branchly.persistence.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.port.RelationshipRepository;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * {@link RelationshipRepository} backed by Spring Data JPA. Converts between domain and
 * entity at the boundary.
 */
@Repository
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RelationshipRepositoryAdapter implements RelationshipRepository {

    /** Spring Data repository for {@code relationship} rows. */
    private final RelationshipJpaRepository jpa;

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean exists(TreeID treeId, RelationshipType type, PersonID personAId, PersonID personBId) {
        return jpa.existsByTreeIdAndTypeAndPersonAIdAndPersonBId(
                treeId.id(), type, personAId.id(), personBId.id());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Relationship> findByTree(TreeID treeId) {
        return jpa.findByTreeId(treeId.id()).stream()
                .map(RelationshipJpaEntity::toDomain)
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Relationship save(Relationship relationship) {
        return jpa.save(RelationshipJpaEntity.fromDomain(relationship)).toDomain();
    }

}
