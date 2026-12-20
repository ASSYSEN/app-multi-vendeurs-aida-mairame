package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.MethodePaiement;

import java.math.BigDecimal;

/** Simulateur local : accepte les paiements de montant strictement positif. */
public class SimulateurPaiement implements PasserellePaiement {
    private final boolean accepterPaiements;

    public SimulateurPaiement() {
        this(true);
    }

    public SimulateurPaiement(boolean accepterPaiements) {
        this.accepterPaiements = accepterPaiements;
    }

    @Override
    public boolean accepter(BigDecimal montant, MethodePaiement methode, String cleIdempotence) {
        return accepterPaiements && montant != null && montant.signum() > 0
                && methode != null && cleIdempotence != null;
    }
}
