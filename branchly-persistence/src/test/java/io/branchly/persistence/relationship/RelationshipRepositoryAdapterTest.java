package io.branchly.persistence.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipID;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.TreeID;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Unit tests for {@link RelationshipRepositoryAdapter}, with the Spring Data repository mocked. */
@Tag("relationshipRepositoryAdapterTest")
class RelationshipRepositoryAdapterTest extends BaseMockitoTest {

    /** The tree every test works in. */
    private final TreeID tree = TreeID.newId();

    /** Mocked Spring Data repository. */
    @Mock
    private RelationshipJpaRepository jpaMock;

    /** The adapter under test, wired to the mock. */
    @InjectMocks
    private RelationshipRepositoryAdapter adapterSUT;

    /** Saving maps the edge to an entity and back without losing a field. */
    @Test
    void givenParentChildEdge_whenSaving_thenSameEdgeIsReturned() {
        // Given
        Relationship edge = parentChild();
        when(jpaMock.save(any(RelationshipJpaEntity.class))).thenAnswer(call -> call.getArgument(0));

        // When
        Relationship saved = adapterSUT.save(edge);

        // Then
        assertEquals(edge, saved);
    }

    /** The domain IDs are unwrapped to the raw UUIDs the derived query expects. */
    @Test
    void givenStoredEdge_whenCheckingExists_thenRawIdsArePassedToQuery() {
        // Given
        var parent = PersonID.newId();
        var child = PersonID.newId();
        when(jpaMock.existsByTreeIdAndTypeAndPersonAIdAndPersonBId(
                tree.id(), RelationshipType.PARENT_CHILD, parent.id(), child.id())).thenReturn(true);

        // When
        boolean exists = adapterSUT.exists(tree, RelationshipType.PARENT_CHILD, parent, child);

        // Then
        assertTrue(exists);
    }

    /** Every entity the query returns is mapped back to a domain edge, in order. */
    @Test
    void givenTwoStoredEdges_whenFindingByTree_thenBothAreMappedToDomain() {
        // Given
        Relationship first = parentChild();
        Relationship second = parentChild();
        when(jpaMock.findByTreeId(tree.id())).thenReturn(List.of(
            RelationshipJpaEntity.fromDomain(first), RelationshipJpaEntity.fromDomain(second)));

        // When
        List<Relationship> found = adapterSUT.findByTree(tree);

        // Then
        assertEquals(List.of(first, second), found);
    }

    /**
     * Builds a parent-child edge between two new people in the test tree.
     *
     * @return the edge
     */
    private Relationship parentChild() {
        return Relationship.parentChild(RelationshipID.newId(), tree, PersonID.newId(), PersonID.newId());
    }

}