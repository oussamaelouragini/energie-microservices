package tn.epi.energie.security.exception;

/**
 * Levee lors d'une inscription avec un email deja utilise (reponse HTTP 409).
 */
public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}
