package tn.epi.energie.security.exception;

/**
 * Levee lorsque l'email ou le mot de passe fourni a la connexion est incorrect (reponse HTTP 401).
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
