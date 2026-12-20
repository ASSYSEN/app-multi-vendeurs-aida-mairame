package sn.isep.marketplace.service.exception;

public class ConflitVersionOffreException extends RuntimeException {
    public ConflitVersionOffreException(Long id) {
        super("Le stock de l'offre " + id + " a été modifié par une autre opération. Actualisez puis réessayez.");
    }
}
