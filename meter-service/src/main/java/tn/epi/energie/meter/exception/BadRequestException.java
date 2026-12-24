package tn.epi.energie.meter.exception;

/**
 * Levee lorsqu'une requete est invalide au sens metier (traduite en HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
