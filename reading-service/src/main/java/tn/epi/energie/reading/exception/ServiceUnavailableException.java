package tn.epi.energie.reading.exception;

/**
 * Levee lorsqu'un service distant (meter-service) ou RabbitMQ est indisponible
 * (traduite en HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
