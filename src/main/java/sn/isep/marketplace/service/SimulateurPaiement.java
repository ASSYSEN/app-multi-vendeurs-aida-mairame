package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.MethodePaiement;

import java.math.BigDecimal;

/** Simulateur local : accepte les paiements de montant strictement positif. */
public class SimulateurPaiement implements PasserellePaiement {
    @Override
    public boolean accepter(BigDecimal montant, MethodePaiement methode, String cleIdempotence) {
        return montant != null && montant.signum() > 0 && methode != null && cleIdempotence != null;
    }
}
