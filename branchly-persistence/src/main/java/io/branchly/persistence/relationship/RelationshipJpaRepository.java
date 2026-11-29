package io.branchly.persistence.relationship;

import io.branchly.domain.relationship.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data access to {@code relationship} rows.
 */
interface RelationshipJpaRepository extends JpaRepository<RelationshipJpaEntity, UUID> {

    /**
     * Checks whether this exact edge is already stored.
     *
     * @param treeId    the tree's identifier
     * @param type      the relationship type
     * @param personAId the parent, or the lower partner ID
     * @param personBId the child, or the higher partner ID
     * @return {@code true} if the edge exists
     */
    boolean existsByTreeIdAndTypeAndPersonAIdAndPersonBId(
            UUID treeId, RelationshipType type, UUID personAId, UUID personBId);

    /**
     * Finds every relationship in a tree.
     *
     * @param treeId the tree's identifier
     * @return the tree's relationships, in no particular order
     */
    List<RelationshipJpaEntity> findByTreeId(UUID treeId);


}
