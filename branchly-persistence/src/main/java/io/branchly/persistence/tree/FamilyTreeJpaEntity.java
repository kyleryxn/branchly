package io.branchly.persistence.tree;

import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA mapping for the {@code family_tree} table. Kept separate from the domain {@code FamilyTree}; convert with
 * {@link #fromDomain} and {@link #toDomain}.
 */
@Entity
@Table(name = "family_tree")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class FamilyTreeJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

     /**
     * Copies a domain tree into a new entity.
     *
     * @param tree the domain tree
     * @return an entity ready to persist
     */
     static FamilyTreeJpaEntity fromDomain(FamilyTree tree) {
         var entity = new FamilyTreeJpaEntity();

         entity.id = tree.treeID().id();
         entity.name = tree.name();
         entity.description = tree.description();
         entity.createdAt = tree.createdAt();

         return entity;
     }

     /**
     * Rebuilds the domain tree, running its validation again.
     *
     * @return the domain tree
     */
     FamilyTree toDomain() {
         return new FamilyTree(new TreeID(id), name, description, createdAt);
     }

}
