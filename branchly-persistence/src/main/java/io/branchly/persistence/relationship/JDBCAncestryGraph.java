package io.branchly.persistence.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.port.AncestryGraph;
import io.branchly.domain.tree.TreeID;
import io.branchly.persistence.sql.SqlResourceLoader;
import org.jspecify.annotations.NonNull;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.UUID;

/**
 * {@link AncestryGraph} implemented with a recursive SQL query over the {@code relationship} table.
 */
@Repository
class JDBCAncestryGraph implements AncestryGraph {

    /**
     * Spring's named-parameter JDBC template.
     */
    private final NamedParameterJdbcTemplate jdbc;

    /**
     * The recursive ancestry query, loaded from {@code sql/relationship/is-ancestor-of.sql}.
     */
    private final String isAncestorOfSql;

    /**
     * Creates the graph and loads its query.
     *
     * @param jdbc Spring's named-parameter JDBC template
     * @param sql  loader for the query files
     */
    JDBCAncestryGraph(NamedParameterJdbcTemplate jdbc, SqlResourceLoader sql) {
        this.jdbc = jdbc;
        this.isAncestorOfSql = sql.load("relationship/is-ancestor-of.sql");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Walks parent-child edges upward from {@code descendant} with a recursive CTE.
     */
    @Override
    public boolean isAncestorOf(TreeID treeId, PersonID ancestor, PersonID descendant) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        isAncestorOfSql,
                        getTreeId(treeId, ancestor, descendant),
                        Boolean.class));
    }

    private static @NonNull Map<String, UUID> getTreeId(TreeID treeId, PersonID ancestor, PersonID descendant) {
        return Map.of(
                "treeId", treeId.id(),
                "ancestor", ancestor.id(),
                "descendant", descendant.id());
    }

}
