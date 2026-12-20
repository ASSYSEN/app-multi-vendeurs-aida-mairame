package sn.isep.marketplace.service;

import sn.isep.marketplace.modele.EvenementSuivi;
import sn.isep.marketplace.modele.Expedition;
import sn.isep.marketplace.modele.StatutLivraison;

import java.time.LocalDateTime;

/** Produit un événement de suivi à chaque avancée explicite par le vendeur. */
public class TransporteurSimuleur implements TransporteurSimule {
    private final boolean livraisonReussie;

    public TransporteurSimuleur() {
        this(true);
    }

    public TransporteurSimuleur(boolean livraisonReussie) {
        this.livraisonReussie = livraisonReussie;
    }

    @Override
    public EvenementSuivi avancer(Expedition expedition) {
        StatutLivraison suivant = switch (expedition.getStatut()) {
            case EXPEDIEE -> StatutLivraison.EN_TRANSIT;
            case EN_TRANSIT -> livraisonReussie ? StatutLivraison.LIVREE : StatutLivraison.ECHEC;
            case PREPAREE, LIVREE, ECHEC -> throw new IllegalStateException(
                    "Aucun nouvel événement de suivi n'est disponible pour cette expédition.");
        };
        String description = switch (suivant) {
            case EN_TRANSIT -> "Le colis est en transit.";
            case LIVREE -> "Le colis a été livré au destinataire.";
            case ECHEC -> "La livraison a échoué. Le transporteur doit intervenir.";
            case PREPAREE, EXPEDIEE -> throw new IllegalStateException("Événement inattendu.");
        };
        return new EvenementSuivi(LocalDateTime.now(), suivant, description, expedition.getId());
    }
}
