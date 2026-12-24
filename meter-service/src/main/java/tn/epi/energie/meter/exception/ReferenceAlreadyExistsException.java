package tn.epi.energie.meter.exception;

/**
 * Levee lorsqu'une reference de compteur existe deja (traduite en HTTP 409).
 */
public class ReferenceAlreadyExistsException extends RuntimeException {

    public ReferenceAlreadyExistsException(String message) {
        super(message);
    }
}
