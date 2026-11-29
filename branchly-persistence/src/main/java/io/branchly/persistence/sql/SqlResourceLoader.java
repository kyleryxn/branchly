package io.branchly.persistence.sql;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Loads SQL query files from {@code classpath:sql/}. */
@Component
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class SqlResourceLoader  {

    /** Root of the query files on the classpath. */
    private static final String SQL_ROOT = "classpath:sql/";

    /** Spring's resource loader; the application context itself. */
    private final ResourceLoader resourceLoader;

    /**
     * Reads a query file as UTF-8 text.
     *
     * @param path the file's path under {@code sql/}, e.g. {@code relationship/is-ancestor-of.sql}
     * @return the file's contents
     * @throws IllegalStateException if the file doesn't exist
     * @throws UncheckedIOException  if the file exists but can't be read
     */
    public String load(String path) {
        Resource resource = resourceLoader.getResource(SQL_ROOT + path);

        if (!resource.exists()) {
            throw new IllegalStateException(String.format("Resource not found: %s", SQL_ROOT + path));
        }

        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Couldn't read SQL file: " + SQL_ROOT + path, e);
        }
    }

}
