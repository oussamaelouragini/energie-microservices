package tn.epi.energie.meter.exception;

/**
 * Levee lorsqu'un client tente d'acceder a une ressource qui ne lui appartient pas
 * (traduite en HTTP 403).
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
