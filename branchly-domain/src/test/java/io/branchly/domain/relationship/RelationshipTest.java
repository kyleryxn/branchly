package io.branchly.domain.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link Relationship} construction rules and partner ordering.
 */
@Tag("relationshipTests")
class RelationshipTest {
    private final TreeID tree = TreeID.newId();

    /**
     * Nobody can be related to themselves, whatever the relationship type.
     *
     * @param type each relationship type in turn
     */
    @ParameterizedTest(name = "{0}", quoteTextArguments = false)
    @EnumSource(RelationshipType.class)
    void givenSamePersonOnBothEnds_whenCreatingRelationship_thenIllegalArgumentExceptionIsThrown(RelationshipType type) {
        // Given
        var alex = PersonID.newId();

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new Relationship(RelationshipID.newId(), tree, alex, alex, type));

    }

    /**
     * Creating a partnership in either order produces the same endpoints. Random IDs, so it runs 20 times.
     */
    @RepeatedTest(20)
    void givenTwoPeople_whenCreatingPartnershipInEitherOrder_thenEndpointsAreTheSame() {
        // Given
        var p1 = PersonID.newId();
        var p2 = PersonID.newId();

        // When
        Relationship ab = Relationship.partner(RelationshipID.newId(), tree, p1, p2);
        Relationship ba = Relationship.partner(RelationshipID.newId(), tree, p2, p1);

        // Then
        assertEquals(ab.personAId(), ba.personAId());
        assertEquals(ab.personBId(), ba.personBId());
    }

    /**
     * Partner ordering matches PostgreSQL's unsigned UUID order, not {@code UUID.compareTo}, which compares
     * signed longs and so puts a UUID with its top bit set ({@code 8…}) first.
     *
     * @param low  the UUID PostgreSQL sorts first
     * @param high the UUID PostgreSQL sorts second
     */
    @ParameterizedTest(name = "{0} < {1}", quoteTextArguments = false)
    @CsvSource({
            "00000000-0000-4000-8000-000000000000, 80000000-0000-4000-8000-000000000000", // top bit, high half
            "7fffffff-ffff-4fff-bfff-ffffffffffff, 80000000-0000-4000-8000-000000000000", // either side of the sign bit
            "00000000-0000-4000-0000-000000000000, 00000000-0000-4000-8000-000000000000"  // top bit, low half
    })
    void givenIdsThatSortDifferentlyAsSignedNumbers_whenCreatingPartnership_thenPostgresOrderIsUsed(UUID low, UUID high) {
        // Given
        var lowId = new PersonID(low);
        var highId = new PersonID(high);

        // When
        Relationship partnership = Relationship.partner(RelationshipID.newId(), tree, highId, lowId);

        // Then
        assertEquals(lowId, partnership.personAId());
    }

}