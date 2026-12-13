package sn.isep.marketplace.service.exception;

public class OffreIntrouvableException extends RuntimeException {
    public OffreIntrouvableException(Long id) {
        super("Aucune offre trouvée avec l'identifiant " + id + ".");
    }
}