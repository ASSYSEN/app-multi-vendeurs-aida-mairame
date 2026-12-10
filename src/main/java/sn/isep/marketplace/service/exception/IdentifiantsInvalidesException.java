package sn.isep.marketplace.service.exception;

public class IdentifiantsInvalidesException extends RuntimeException {
    public IdentifiantsInvalidesException() { super("E-mail ou mot de passe incorrect."); }
}
