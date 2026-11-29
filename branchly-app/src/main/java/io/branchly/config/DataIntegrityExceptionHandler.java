package io.branchly.config;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps database constraint violations that slipped past the use-case checks to {@code 409 Conflict}. */
@RestControllerAdvice
class DataIntegrityExceptionHandler {

    /**
     * Maps a constraint violation, typically a duplicate edge saved by two concurrent requests, to
     * {@code 409 Conflict}. The database's own message names constraints and columns, so the client
     * gets a generic one.
     *
     * @param ex the exception
     * @return the problem detail sent to the client
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The change conflicts with existing data");
    }

}
