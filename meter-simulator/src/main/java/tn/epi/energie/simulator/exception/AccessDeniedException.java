package tn.epi.energie.simulator.exception;

/**
 * Levee lorsqu'un client tente une action reservee aux administrateurs (HTTP 403).
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
