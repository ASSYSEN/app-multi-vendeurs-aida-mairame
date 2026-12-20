package sn.isep.marketplace.service.exception;

public class AdresseLivraisonIntrouvableException extends RuntimeException {
    public AdresseLivraisonIntrouvableException(Long id) {
        super("Aucune adresse de livraison trouvée avec l'identifiant " + id + ".");
    }
}
