package io.branchly.persistence.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;
import io.branchly.persistence.sql.SqlResourceLoader;
import io.branchly.testsupport.BaseMockitoTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** Unit tests for {@link JDBCAncestryGraph}, with the JDBC template and the SQL loader mocked. */
@Tag("jdbcAncestryGraphTest")
class JDBCAncestryGraphTest extends BaseMockitoTest {

    /** The graph under test, created after the loader is stubbed. */
    private JDBCAncestryGraph graphSut;

    /** The tree every test asks about. */
    private final TreeID treeId = TreeID.newId();

    /** The possible ancestor. */
    private final PersonID ancestor = PersonID.newId();

    /** The possible descendant. */
    private final PersonID descendant = PersonID.newId();

    /** Stand-in for the query text; the mocked template only needs to see the same string. */
    private static final String SQL = "-- is-ancestor-of";

    /** Mocked named-parameter JDBC template. */
    @Mock
    private NamedParameterJdbcTemplate templateMock;

    /** Mocked query loader. */
    @Mock
    private SqlResourceLoader sqlLoaderMock;

    /**
     * The named parameters the query file expects.
     *
     * @return the parameter map
     */
    private Map<String, Object> params() {
        return Map.of("treeId", treeId.id(), "ancestor", ancestor.id(), "descendant", descendant.id());
    }

    /** Stubs the loader, then builds the graph, whose constructor loads the query. */
    @BeforeEach
    void createGraph() {
        when(sqlLoaderMock.load("relationship/is-ancestor-of.sql")).thenReturn(SQL);
        graphSut = new JDBCAncestryGraph(templateMock, sqlLoaderMock);
    }

    /** The IDs are bound by name and a {@code true} row means "is an ancestor". */
    @Test
    void givenQueryFindsAncestor_whenCheckingAncestry_thenTrueIsReturned() {
        // Given
        when(templateMock.queryForObject(SQL, params(), Boolean.class)).thenReturn(true);

        // When
        boolean result = graphSut.isAncestorOf(treeId, ancestor, descendant);

        // Then
        assertTrue(result);
    }

    /**
     * Both {@code false} and a {@code null} result mean "not an ancestor".
     *
     * @param queryResult what the driver returns
     */
    @ParameterizedTest(name = "Query returns {0}")
    @NullSource
    @ValueSource(booleans = false)
    void givenQueryFindsNoAncestor_whenCheckingAncestry_thenFalseIsReturned(Boolean queryResult) {
        // Given
        when(templateMock.queryForObject(SQL, params(), Boolean.class)).thenReturn(queryResult);

        // When
        boolean result = graphSut.isAncestorOf(treeId, ancestor, descendant);

        // Then
        assertFalse(result);
    }

}