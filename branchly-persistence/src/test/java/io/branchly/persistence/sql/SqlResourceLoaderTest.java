package io.branchly.persistence.sql;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link SqlResourceLoader}, reading from the test classpath. */
@Tag("sqlResourceLoaderTest")
class SqlResourceLoaderTest {

    /** The loader under test, backed by Spring's plain classpath resource loader. */
    private final SqlResourceLoader loader = new SqlResourceLoader(new DefaultResourceLoader());

    /** The ancestry query is on the classpath at the path {@code JdbcAncestryGraph} asks for. */
    @Test
    void givenAncestryQueryFile_whenLoading_thenRecursiveQueryIsReturned() {
        // Given
        String sql = loader.load("relationship/is-ancestor-of.sql");

        // When / Then
        assertTrue(sql.contains("WITH RECURSIVE"));
    }

    /** A missing file fails with a clear message instead of an empty query. */
    @Test
    void givenMissingFile_whenLoading_thenIllegalStateExceptionIsThrown() {
        // When / Then
        assertThrows(IllegalStateException.class, () -> loader.load("relationship/missing.sql"));
    }

}