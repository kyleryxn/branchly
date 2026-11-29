package io.branchly.persistence.tree;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data access to {@code family_tree} rows.
 */
interface FamilyTreeJpaRepository extends JpaRepository<FamilyTreeJpaEntity, UUID> {

    /**
     * Loads a tree entity with a pessimistic write lock ({@code SELECT ... FOR UPDATE}).
     *
     * @param id the tree's identifier
     * @return the locked entity, or empty if none exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE) // SELECT ... FOR UPDATE
    @Query("SELECT t FROM FamilyTreeJpaEntity t WHERE t.id = :id")
    Optional<FamilyTreeJpaEntity> lockById(@Param("id") UUID id);

}
