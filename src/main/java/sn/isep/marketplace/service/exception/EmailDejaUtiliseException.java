package sn.isep.marketplace.service.exception;

public class EmailDejaUtiliseException extends RuntimeException {
    public EmailDejaUtiliseException() { super("Cette adresse e-mail est déjà utilisée."); }
    public EmailDejaUtiliseException(Throwable cause) {
        super("Cette adresse e-mail est déjà utilisée.", cause);
    }
}
