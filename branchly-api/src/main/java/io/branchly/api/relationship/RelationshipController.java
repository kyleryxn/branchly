package io.branchly.api.relationship;

import io.branchly.application.relationship.AddParentChildCommand;
import io.branchly.application.relationship.AddParentChildUseCase;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * REST endpoints for the relationships within a tree.
 */
@RestController
@RequestMapping("/api/v1/trees/{treeId}/relationships")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class RelationshipController {

    /**
     * The use case for parent-child edges.
     */
    private final AddParentChildUseCase addParentChild;

    /**
     * Creates a relationship in a tree. Only {@code PARENT_CHILD} is supported so far.
     *
     * @param treeId  the tree, from the URL
     * @param request the relationship type and its two people
     * @return {@code 201 Created} with the new relationship and a {@code Location} header
     * @throws IllegalArgumentException if the type is missing or isn't supported yet
     */
    @PostMapping
    public ResponseEntity<RelationshipResponse> create(@PathVariable UUID treeId, @RequestBody CreateRelationshipRequest request) {
        if (request.type() == null) {
            throw new IllegalArgumentException("Relationship type is required");
        }

        if (request.type() != RelationshipType.PARENT_CHILD) {
            // Add an AddPartnerUseCase (same steps, no cycle check) and dispatch to it here.
            throw new IllegalArgumentException("Relationship type " + request.type() + " isn't supported yet");
        }

        Relationship saved = addParentChild.handle(new AddParentChildCommand(
                new TreeID(treeId), new PersonID(request.personAId()), new PersonID(request.personBId())
        ));

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.relationshipID().id())
                .toUri();

        return ResponseEntity.created(location).body(RelationshipResponse.from(saved));
    }

}
