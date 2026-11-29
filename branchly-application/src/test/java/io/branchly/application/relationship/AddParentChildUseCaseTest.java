package io.branchly.application.relationship;

import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.person.PersonName;
import io.branchly.domain.person.Sex;
import io.branchly.domain.port.AncestryGraph;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.RelationshipRepository;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AddParentChildUseCase}, with its four ports mocked.
 */
@Tag("parentChildUseCaseTests")
class AddParentChildUseCaseTest extends BaseMockitoTest {

    /**
     * Mocked tree storage; provides the lock.
     */
    @Mock
    private FamilyTreeRepository treesMock;

    /**
     * Mocked person lookup.
     */
    @Mock
    private PersonRepository peopleMock;

    /**
     * Mocked relationship storage.
     */
    @Mock
    private RelationshipRepository relationshipsMock;

    /**
     * Mocked ancestry query.
     */
    @Mock
    private AncestryGraph ancestryMock;

    /**
     * The use case under test, built by Mockito from the four mocks.
     */
    @InjectMocks
    private AddParentChildUseCase useCaseSUT;

    /**
     * The tree every test works in.
     */
    private final TreeID treeId = TreeID.newId();

    /**
     * The parent in the edge being added.
     */
    private final PersonID parentId = PersonID.newId();

    /**
     * The child in the edge being added.
     */
    private final PersonID childId = PersonID.newId();

    /**
     * A valid edge is saved with the parent as person A, after the lock and both checks.
     */
    @Test
    void givenValidEdge_whenAddingParentChild_thenEdgeIsSavedAfterLockAndChecks() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);
        givenPerson(childId, treeId);
        when(relationshipsMock.exists(treeId, RelationshipType.PARENT_CHILD, parentId, childId)).thenReturn(false);
        when(ancestryMock.isAncestorOf(treeId, childId, parentId)).thenReturn(false);
        when(relationshipsMock.save(any(Relationship.class))).thenAnswer(call -> call.getArgument(0));

        // When
        Relationship saved = useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId));

        // Then
        assertEquals(RelationshipType.PARENT_CHILD, saved.type());
        assertEquals(parentId, saved.personAId());
        assertEquals(childId, saved.personBId());
        InOrder order = inOrder(treesMock, relationshipsMock, ancestryMock);
        order.verify(treesMock).lockForUpdate(treeId);
        order.verify(relationshipsMock).exists(treeId, RelationshipType.PARENT_CHILD, parentId, childId);
        order.verify(ancestryMock).isAncestorOf(treeId, childId, parentId);
        order.verify(relationshipsMock).save(any(Relationship.class));
    }

    /**
     * An edge that already exists is rejected before the cycle check, and nothing is saved.
     */
    @Test
    void givenEdgeAlreadyExists_whenAddingSameEdge_thenDuplicateRelationshipExceptionIsThrown() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);
        givenPerson(childId, treeId);
        when(relationshipsMock.exists(treeId, RelationshipType.PARENT_CHILD, parentId, childId)).thenReturn(true);

        // When / Then
        assertThrows(DuplicateRelationshipException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId)));
        verifyNoInteractions(ancestryMock);
        verify(relationshipsMock, never()).save(any());
    }

    /**
     * If the child is already an ancestor of the parent, the edge would close a cycle and is rejected.
     */
    @Test
    void givenChildIsAncestorOfParent_whenAddingParentChild_thenAncestryCycleExceptionIsThrown() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);
        givenPerson(childId, treeId);
        when(ancestryMock.isAncestorOf(treeId, childId, parentId)).thenReturn(true);

        // When / Then
        assertThrows(AncestryCycleException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId)));
        verify(relationshipsMock, never()).save(any());
    }

    /**
     * A person can't be their own parent; {@code Relationship.parentChild} rejects it before saving.
     */
    @Test
    void givenSamePersonAsParentAndChild_whenAddingParentChild_thenIllegalArgumentExceptionIsThrown() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, parentId)));
        verify(relationshipsMock, never()).save(any());
    }

    /**
     * Both people must belong to the tree named in the command.
     */
    @Test
    void givenChildInAnotherTree_whenAddingParentChild_thenIllegalArgumentExceptionIsThrown() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);
        givenPerson(childId, TreeID.newId());

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId)));
        verifyNoInteractions(relationshipsMock, ancestryMock);
    }

    /**
     * An unknown tree is reported as not found, and nothing else is read or written.
     */
    @Test
    void givenUnknownTree_whenAddingParentChild_thenNoSuchElementExceptionIsThrown() {
        // Given
        when(treesMock.lockForUpdate(treeId)).thenReturn(Optional.empty());

        // When / Then
        assertThrows(NoSuchElementException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId)));
        verifyNoInteractions(peopleMock, relationshipsMock, ancestryMock);
    }

    /**
     * An unknown person is reported as not found, before any relationship query.
     */
    @Test
    void givenUnknownChild_whenAddingParentChild_thenNoSuchElementExceptionIsThrown() {
        // Given
        givenTreeExists();
        givenPerson(parentId, treeId);
        when(peopleMock.findById(childId)).thenReturn(Optional.empty());

        // When / Then
        assertThrows(NoSuchElementException.class,
                () -> useCaseSUT.handle(new AddParentChildCommand(treeId, parentId, childId)));
        verifyNoInteractions(relationshipsMock, ancestryMock);
    }

    /**
     * Stubs the lock so the test tree exists.
     */
    private void givenTreeExists() {
        FamilyTree tree = new FamilyTree(treeId, "Test tree", null, Instant.parse("2026-01-01T00:00:00Z"));
        when(treesMock.lockForUpdate(treeId)).thenReturn(Optional.of(tree));
    }

    /**
     * Stubs the person lookup to return a person with only a given name.
     *
     * @param id   the person's ID
     * @param tree the tree the person belongs to
     */
    private void givenPerson(PersonID id, TreeID tree) {
        Person person = new Person(id, tree, new PersonName("Pat", null), Sex.UNKNOWN, null, null, null, null);
        when(peopleMock.findById(id)).thenReturn(Optional.of(person));
    }

}
