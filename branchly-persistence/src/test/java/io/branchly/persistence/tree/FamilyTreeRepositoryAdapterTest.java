package io.branchly.persistence.tree;

import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link FamilyTreeRepositoryAdapter}, with the Spring Data repository mocked.
 */
@Tag("familyTreeRepositoryAdapterTests")
class FamilyTreeRepositoryAdapterTest extends BaseMockitoTest {

    /**
     * Mocked Spring Data repository.
     */
    @Mock
    private FamilyTreeJpaRepository jpaMock;

    /**
     * The adapter under test, wired to the mock.
     */
    @InjectMocks
    private FamilyTreeRepositoryAdapter adapterSUT;

    /**
     * Locking uses the pessimistic-lock query, never the plain {@code findById}.
     */
    @Test
    void givenStoredTree_whenLockingForUpdate_thenLockingQueryIsUsed() {
        // Given
        var tree = new FamilyTree(TreeID.newId(), "Family", null,
                Instant.parse(Instant.now().toString()));
        when(jpaMock.lockById(tree.treeID().id())).thenReturn(Optional.of(FamilyTreeJpaEntity.fromDomain(tree)));

        // When
        Optional<FamilyTree> locked = adapterSUT.lockForUpdate(tree.treeID());

        // Then
        assertTrue(locked.isPresent());
        assertEquals(tree.treeID(), locked.get().treeID());
        verify(jpaMock, never()).findById(any());
    }

    /** An unknown tree locks nothing and comes back empty. */
    @Test
    void givenUnknownTree_whenLockingForUpdate_thenResultIsEmpty() {
        // Given
        var unknown = TreeID.newId();
        when(jpaMock.lockById(unknown.id())).thenReturn(Optional.empty());

        // When
        Optional<FamilyTree> locked = adapterSUT.lockForUpdate(unknown);

        // Then
        assertTrue(locked.isEmpty());
    }

}