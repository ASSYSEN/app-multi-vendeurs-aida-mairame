package sn.isep.marketplace.service.exception;

public class PaiementTransactionException extends RuntimeException {
    public PaiementTransactionException(Long idCommande, Throwable cause) {
        super("Le paiement de la commande " + idCommande
                + " a été accepté par la passerelle, mais son enregistrement a échoué. Un remboursement est requis.", cause);
    }
}
