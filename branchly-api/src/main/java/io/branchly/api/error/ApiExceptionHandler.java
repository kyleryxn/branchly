package io.branchly.api.error;

import io.branchly.application.place.PlaceCycleException;
import io.branchly.application.relationship.AncestryCycleException;
import io.branchly.application.relationship.DuplicateRelationshipException;
import io.branchly.domain.port.PlaceDirectoryException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.DateTimeException;
import java.util.NoSuchElementException;

/** Translates exceptions from the use cases into RFC 9457 {@code ProblemDetail} responses. */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Maps a missing tree or person to {@code 404 Not Found}.
     *
     * @param ex the exception
     * @return the problem detail sent to the client
     */
    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail notFound(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Maps a duplicate edge, an ancestry cycle, or a place cycle to {@code 409 Conflict}.
     *
     * @param ex the exception
     * @return the problem detail sent to the client
     */
    @ExceptionHandler({DuplicateRelationshipException.class, AncestryCycleException.class, PlaceCycleException.class})
    ProblemDetail conflict(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Maps an outside place directory that can't answer, such as GeoNames being down or not set up, to
     * {@code 503 Service Unavailable}. The message says what to do.
     *
     * @param ex the exception
     * @return the problem detail sent to the client
     */
    @ExceptionHandler(PlaceDirectoryException.class)
    ProblemDetail directoryUnavailable(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    /**
     * Maps invalid input, including impossible dates, to {@code 400 Bad Request}.
     *
     * @param ex the exception
     * @return the problem detail sent to the client
     */
    @ExceptionHandler({IllegalArgumentException.class, DateTimeException.class})
    ProblemDetail badRequest(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

}
