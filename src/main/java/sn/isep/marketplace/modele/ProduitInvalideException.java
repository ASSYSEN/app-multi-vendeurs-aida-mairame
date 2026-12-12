package sn.isep.marketplace.modele;

public class ProduitInvalideException extends RuntimeException {
    public ProduitInvalideException(String message) {
        super(message);
    }
}