package sn.isep.marketplace.service.exception;

public class CategorieDejaExistanteException extends RuntimeException {
    public CategorieDejaExistanteException(String nom) {
        super("Une catégorie nommée « " + nom + " » existe déjà.");
    }
}
