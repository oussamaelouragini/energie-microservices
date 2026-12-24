package tn.epi.energie.reading.exception;

/**
 * Levee lorsqu'un client accede a une ressource qui ne lui appartient pas (HTTP 403).
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
