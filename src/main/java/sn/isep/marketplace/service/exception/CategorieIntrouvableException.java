package sn.isep.marketplace.service.exception;

public class CategorieIntrouvableException extends RuntimeException {
    public CategorieIntrouvableException(Long id) {
        super("Aucune catégorie trouvée avec l'identifiant " + id + ".");
    }
}
