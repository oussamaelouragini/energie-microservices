package tn.epi.energie.reading.exception;

/**
 * Levee lorsqu'une ressource demandee n'existe pas (traduite en HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
