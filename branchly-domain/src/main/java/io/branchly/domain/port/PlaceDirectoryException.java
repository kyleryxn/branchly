package io.branchly.domain.port;

/**
 * Thrown when the outside {@link PlaceDirectory} can't answer: it's unreachable, refuses the request, or
 * isn't set up. The message says which, for the user.
 */
public class PlaceDirectoryException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message what went wrong, for the user
     */
    public PlaceDirectoryException(String message) {
        super(message);
    }

    /**
     * Creates the exception with its cause.
     *
     * @param message what went wrong, for the user
     * @param cause   the underlying failure
     */
    public PlaceDirectoryException(String message, Throwable cause) {
        super(message, cause);
    }

}
