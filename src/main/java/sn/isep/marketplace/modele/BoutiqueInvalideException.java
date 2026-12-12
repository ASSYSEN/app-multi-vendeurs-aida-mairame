package sn.isep.marketplace.modele;

public class BoutiqueInvalideException extends RuntimeException {
    public BoutiqueInvalideException(String message) {
        super(message);
    }
}