package tn.epi.energie.notification.exception;

/**
 * Levee lorsqu'une notification demandee n'existe pas (traduite en HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
