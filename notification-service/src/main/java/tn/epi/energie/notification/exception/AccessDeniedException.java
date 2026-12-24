package tn.epi.energie.notification.exception;

/**
 * Levee lorsqu'un client accede a une notification qui ne lui est pas destinee
 * (traduite en HTTP 403).
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
