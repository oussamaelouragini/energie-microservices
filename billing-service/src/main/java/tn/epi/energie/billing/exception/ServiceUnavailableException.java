package tn.epi.energie.billing.exception;

/**
 * Levee lorsqu'un service distant (meter-service ou reading-service) est
 * indisponible (traduite en HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
