package tn.epi.energie.simulator.exception;

/**
 * Levee lorsqu'un compteur ou une ressource demande n'existe pas (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
