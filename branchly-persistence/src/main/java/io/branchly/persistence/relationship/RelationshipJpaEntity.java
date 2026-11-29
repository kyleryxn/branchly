package io.branchly.persistence.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipID;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.TreeID;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * JPA mapping for the {@code relationship} table. Relationships are immutable, so every column is
 * {@code updatable = false}.
 */
@Entity
@Table(name = "relationship")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RelationshipJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tree_id", nullable = false, updatable = false)
    private UUID treeId;

    @Column(name = "person_a_id", nullable = false, updatable = false)
    private UUID personAId;

    @Column(name = "person_b_id", nullable = false, updatable = false)
    private UUID personBId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RelationshipType type;

    /**
     * Copies a domain relationship into a new entity.
     *
     * @param relationship the domain relationship
     * @return an entity ready to persist
     */
    static RelationshipJpaEntity fromDomain(Relationship relationship) {
        var entity = new RelationshipJpaEntity();

        entity.id = relationship.relationshipID().id();
        entity.treeId = relationship.treeId().id();
        entity.personAId = relationship.personAId().id();
        entity.personBId = relationship.personBId().id();
        entity.type = relationship.type();

        return entity;
    }

    /**
     * Rebuilds the domain relationship, running its validation again.
     *
     * @return the domain relationship
     */
    Relationship toDomain() {
        return new Relationship(
                new RelationshipID(id),
                new TreeID(treeId),
                new PersonID(personAId),
                new PersonID(personBId),
                type
        );
    }

}
