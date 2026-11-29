package io.branchly.persistence.person;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data access to {@code person} rows. Spring generates the implementation at startup.
 */
interface PersonJpaRepository extends JpaRepository<PersonJpaEntity, UUID> {

    /**
     * Finds every person in a tree.
     *
     * @param treeId the tree's identifier
     * @return the tree's people, in no particular order
     */
    List<PersonJpaEntity> findByTreeId(UUID treeId);

}
