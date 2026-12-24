package tn.epi.energie.billing.exception;

/**
 * Levee lorsqu'un client accede a une facture qui ne lui appartient pas (HTTP 403).
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
