package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.MethodePaiement;

import java.math.BigDecimal;

public interface PasserellePaiement {
    /** La passerelle traite les appels avec une même clé comme une seule transaction. */
    boolean accepter(BigDecimal montant, MethodePaiement methode, String cleIdempotence);
}
