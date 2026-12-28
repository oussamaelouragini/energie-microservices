package tn.epi.energie.simulator.exception;

/**
 * Levee lorsqu'un service distant (reading-service ou meter-service) est
 * indisponible (HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
