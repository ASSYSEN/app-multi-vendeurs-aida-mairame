package sn.isep.marketplace.service.exception;

public class ProduitInvalideException extends RuntimeException {
    public ProduitInvalideException(String message) {
        super(message);
    }
}