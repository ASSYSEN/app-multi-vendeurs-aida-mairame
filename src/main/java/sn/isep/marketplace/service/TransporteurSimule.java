package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;

public interface TransporteurSimule {
    EvenementSuivi avancer(Expedition expedition);

    String genererNumeroSuivi(Long idSousCommande);
}
