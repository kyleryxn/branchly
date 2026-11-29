package io.branchly.api.tree;

import io.branchly.application.place.ListPlacesUseCase;
import io.branchly.application.tree.CreateTreeCommand;
import io.branchly.application.tree.CreateTreeUseCase;
import io.branchly.application.tree.GetTreeGraphUseCase;
import io.branchly.application.tree.GetTreeUseCase;
import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/** REST endpoints for family trees. */
@RestController
@RequestMapping("/api/v1/trees")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class TreeController {

    /** The use case that creates trees. */
    private final CreateTreeUseCase createTree;

    /** The use case that loads one tree. */
    private final GetTreeUseCase getTree;

    /** The use case that loads a tree with its people and relationships. */
    private final GetTreeGraphUseCase getTreeGraph;

    /** The use case that loads the gazetteer, to format people's places. */
    private final ListPlacesUseCase listPlaces;

    /**
     * Creates a tree.
     *
     * @param request the tree's name and optional description
     * @return {@code 201 Created} with the new tree and a {@code Location} header
     */
    @PostMapping
    public ResponseEntity<TreeResponse> create(@RequestBody CreateTreeRequest request) {
        FamilyTree saved = createTree.handle(new CreateTreeCommand(request.name(), request.description()));

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.treeID().id())
                .toUri();

        return ResponseEntity.created(location).body(TreeResponse.from(saved));
    }

    /**
     * Loads one tree.
     *
     * @param treeId the tree, from the URL
     * @return the tree
     */
    @GetMapping("/{treeId}")
    public TreeResponse get(@PathVariable UUID treeId) {
        return TreeResponse.from(getTree.handle(new TreeID(treeId)));
    }

    /**
     * Loads a tree's people and relationships in one response, for the frontend's graph view.
     *
     * @param treeId the tree, from the URL
     * @return the tree's people and relationships
     */
    @GetMapping("/{treeId}/graph")
    public TreeGraphResponse graph(@PathVariable UUID treeId) {
        return TreeGraphResponse.from(getTreeGraph.handle(new TreeID(treeId)), listPlaces.handle());
    }

}
