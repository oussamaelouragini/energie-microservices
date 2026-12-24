package tn.epi.energie.security.exception;

/**
 * Levee lorsqu'une ressource demandee n'existe pas (reponse HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
