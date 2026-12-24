package tn.epi.energie.reading.exception;

/**
 * Levee lorsqu'une requete est invalide au sens metier (HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
